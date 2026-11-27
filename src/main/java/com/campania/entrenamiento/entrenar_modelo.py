#!/usr/bin/env python3
"""Build a historical-persistence baseline from dataset.xlsx using only Python's stdlib."""

import argparse
import hashlib
import json
import posixpath
import re
import zipfile
from datetime import datetime, timezone
from decimal import Decimal, InvalidOperation
from pathlib import Path
from xml.etree import ElementTree


NAMESPACES = {
    "main": "http://schemas.openxmlformats.org/spreadsheetml/2006/main",
    "rel": "http://schemas.openxmlformats.org/officeDocument/2006/relationships",
    "pkg": "http://schemas.openxmlformats.org/package/2006/relationships",
}
PARTIES = {"liberal", "consecervador", "independiente"}
PARTY_COLORS = {
    "liberal": "#C8102E",
    "consecervador": "#1D4ED8",
    "independiente": "#6B7280",
}


def read_workbook(path):
    with zipfile.ZipFile(path) as workbook:
        shared_strings = []
        if "xl/sharedStrings.xml" in workbook.namelist():
            root = ElementTree.fromstring(workbook.read("xl/sharedStrings.xml"))
            shared_strings = [
                "".join(node.text or "" for node in item.iter(f"{{{NAMESPACES['main']}}}t"))
                for item in root.findall("main:si", NAMESPACES)
            ]

        root = ElementTree.fromstring(workbook.read("xl/workbook.xml"))
        relationships = ElementTree.fromstring(workbook.read("xl/_rels/workbook.xml.rels"))
        targets = {
            item.attrib["Id"]: item.attrib["Target"]
            for item in relationships.findall("pkg:Relationship", NAMESPACES)
        }
        sheets = []
        for sheet in root.findall("main:sheets/main:sheet", NAMESPACES):
            target = targets[sheet.attrib[f"{{{NAMESPACES['rel']}}}id"]]
            member = posixpath.normpath(posixpath.join("xl", target))
            if target.startswith("/"):
                member = target.lstrip("/")
            sheet_root = ElementTree.fromstring(workbook.read(member))
            rows = {}
            for row in sheet_root.findall(".//main:sheetData/main:row", NAMESPACES):
                values = {}
                for cell in row.findall("main:c", NAMESPACES):
                    column = re.match(r"[A-Z]+", cell.attrib["r"]).group()
                    if column not in {"A", "B"}:
                        continue
                    value = cell.findtext("main:v", default="", namespaces=NAMESPACES)
                    if cell.attrib.get("t") == "s" and value:
                        value = shared_strings[int(value)]
                    elif cell.attrib.get("t") == "inlineStr":
                        value = "".join(
                            node.text or ""
                            for node in cell.iter(f"{{{NAMESPACES['main']}}}t")
                        )
                    values[column] = value
                rows[int(row.attrib["r"])] = values
            sheets.append((sheet.attrib["name"], rows))
        return sheets


def parse_vote(value, sheet_name, party):
    try:
        number = Decimal(value)
    except (InvalidOperation, TypeError):
        raise ValueError(f"Votos inválidos para {party!r} en la hoja {sheet_name!r}.")
    if not number.is_finite() or number < 0 or number != number.to_integral_value():
        raise ValueError(f"Se esperaba un entero no negativo para {party!r} en {sheet_name!r}.")
    return int(number)


def parse_packed_coordinate(value, degree_digits, sheet_name, field_name):
    try:
        raw = Decimal(value)
    except (InvalidOperation, TypeError):
        raise ValueError(f"Coordenada {field_name!r} inválida en la hoja {sheet_name!r}.")
    if not raw.is_finite() or raw != raw.to_integral_value():
        raise ValueError(
            f"La coordenada {field_name!r} en {sheet_name!r} debe ser un entero "
            "con los decimales omitidos."
        )
    digits = len(str(abs(int(raw))))
    if digits <= degree_digits:
        raise ValueError(f"No se puede interpretar la coordenada {field_name!r} en {sheet_name!r}.")
    coordinate = raw.scaleb(-(digits - degree_digits))
    return coordinate.quantize(Decimal("0.0000001"))


def parse_coordinates(rows, sheet_name):
    raw_coordinates = {
        row.get("A", "").strip().casefold(): row.get("B", "")
        for row in rows.values()
        if row.get("A", "").strip().casefold() in {"longitud", "latitud"}
    }
    if not raw_coordinates.get("longitud") or not raw_coordinates.get("latitud"):
        raise ValueError(f"Faltan coordenadas latitud/longitud en la hoja {sheet_name!r}.")

    # En este Excel las etiquetas están intercambiadas y los grados decimales
    # se guardaron como enteros sin punto: la fila 'longitud' contiene latitud.
    latitude = parse_packed_coordinate(raw_coordinates["longitud"], 1, sheet_name, "latitud")
    longitude = parse_packed_coordinate(raw_coordinates["latitud"], 2, sheet_name, "longitud")
    if not Decimal("-90") <= latitude <= Decimal("90"):
        raise ValueError(f"La latitud de {sheet_name!r} está fuera del rango geográfico.")
    if not Decimal("-180") <= longitude <= Decimal("180"):
        raise ValueError(f"La longitud de {sheet_name!r} está fuera del rango geográfico.")
    return latitude, longitude


def train(input_path, output_path, map_output_path):
    sheets = read_workbook(input_path)
    localities = []
    for sheet_name, rows in sheets:
        votes = {}
        for row_number in sorted(rows):
            row = rows[row_number]
            party = row.get("A", "").strip().casefold()
            if party in PARTIES and row.get("B", "") != "":
                votes[party] = parse_vote(row["B"], sheet_name, party)
        if len(votes) != len(PARTIES):
            raise ValueError(
                f"La hoja {sheet_name!r} debe contener los votos agregados de "
                f"{', '.join(sorted(PARTIES))}."
            )
        valid_votes = sum(votes.values())
        if valid_votes == 0:
            raise ValueError(f"La hoja {sheet_name!r} no tiene votos válidos.")
        latitude, longitude = parse_coordinates(rows, sheet_name)
        shares = {
            party: round(vote_count / valid_votes * 100, 4)
            for party, vote_count in sorted(votes.items())
        }
        winner = max(votes, key=votes.get)
        localities.append({
            "cabecera": sheet_name,
            "votos_validos_historicos": valid_votes,
            "votos_por_partido": dict(sorted(votes.items())),
            "porcentaje_votos_validos": shares,
            "latitud": float(latitude),
            "longitud": float(longitude),
            "ganador_base": winner,
            "color": PARTY_COLORS[winner],
        })

    if not localities:
        raise ValueError("El archivo no contiene hojas de resultados.")
    artifact = {
        "nombre_modelo": "linea_base_persistencia_historica",
        "version": 1,
        "entrenado_en_utc": datetime.now(timezone.utc).isoformat(),
        "archivo_fuente": input_path.name,
        "sha256_fuente": hashlib.sha256(input_path.read_bytes()).hexdigest(),
        "elecciones_historicas_detectadas": 1,
        "cabeceras_entrenadas": len(localities),
        "metodo": (
            "Para la siguiente eleccion, reutiliza por cabecera los porcentajes "
            "de votos validos observados en la unica eleccion disponible."
        ),
        "advertencias": [
            "Es una linea base de persistencia, no un modelo predictivo validado.",
            "El archivo solo contiene una eleccion; no permite aprender tendencias temporales "
            "ni medir el error en elecciones futuras.",
            "Las coordenadas se normalizaron para el mapa, no se usan como variables "
            "predictivas y sus etiquetas originales estaban intercambiadas.",
            "Los porcentajes no son probabilidades de victoria.",
        ],
        "predicciones_base": localities,
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(artifact, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    map_output_path.parent.mkdir(parents=True, exist_ok=True)
    map_output_path.write_text(
        json.dumps(
            [
                {
                    "nombre": locality["cabecera"],
                    "latitud": locality["latitud"],
                    "longitud": locality["longitud"],
                    "votosPorPartido": locality["votos_por_partido"],
                    "porcentajeVotosValidos": locality["porcentaje_votos_validos"],
                    "partidoGanadorHistorico": locality["ganador_base"],
                    "color": locality["color"],
                }
                for locality in localities
            ],
            ensure_ascii=False,
            indent=2,
        ) + "\n",
        encoding="utf-8",
    )
    return artifact


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    folder = Path(__file__).resolve().parent
    parser.add_argument("--input", type=Path, default=folder / "dataset.xlsx")
    parser.add_argument("--output", type=Path, default=folder / "modelo_base.json")
    parser.add_argument(
        "--map-output",
        type=Path,
        default=folder.parents[3] / "resources" / "entrenamiento" / "cabeceras-mapa.json",
    )
    args = parser.parse_args()
    artifact = train(args.input.resolve(), args.output.resolve(), args.map_output.resolve())
    print(
        f"Modelo base generado: {args.output.resolve()} "
        f"({artifact['cabeceras_entrenadas']} cabeceras; "
        f"{artifact['elecciones_historicas_detectadas']} eleccion historica). "
        f"Datos del mapa generados: {args.map_output.resolve()}."
    )


if __name__ == "__main__":
    main()
