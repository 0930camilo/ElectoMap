# Modelo electoral base

`modelo_base.json` fue generado desde `dataset.xlsx` por `entrenar_modelo.py`.
El script no requiere paquetes adicionales:

```powershell
python .\entrenar_modelo.py
```

El artefacto conserva, por cabecera, los votos, porcentajes y coordenadas; como
línea base para una elección futura, repite esos porcentajes y el partido con
mayor votación histórica. El entrenamiento también actualiza
`src/main/resources/entrenamiento/cabeceras-mapa.json`, servido por
`GET /api/cabeceras/dataset/mapa`. La respuesta contiene latitud, longitud,
votos, porcentajes, ganador histórico y su color (`liberal`: rojo,
`consecervador`: azul, `independiente`: gris). El endpoint requiere autenticación
y rol de administrador. El resumen agregado se consulta en
`GET /api/cabeceras/dataset/mapa/resumen`: devuelve votos válidos totales,
porcentaje por partido, ganador histórico y diferencias en votos y puntos
porcentuales frente al segundo y frente al ganador.
Para combinar el histórico con los registros actuales del administrador, usa
`GET /api/cabeceras/dataset/mapa/analisis-organizacion`. Devuelve totales
vigentes por cabecera, su porcentaje dentro de los registros de esa
organización, coordenadas y resultados históricos cuando el nombre coincide
exactamente tras normalizar tildes, espacios y mayúsculas. Las cabeceras sin
coordenadas o sin coincidencia incluyen recomendaciones de calidad de datos.
La respuesta solo incluye cifras agregadas, nunca datos personales.
Para seleccionar un partido y comparar las cabeceras coincidentes con su
resultado histórico, consulta
`GET /api/cabeceras/dataset/mapa/avance-partido?partido=liberal` (también
`consecervador` o `independiente`). Devuelve votos y porcentaje históricos,
registros por estado, posibles registros agregados (todos los estados salvo
`NO_INTERESADO`), brecha numérica y avance por cabecera y total. La selección
es para la consulta; no modifica ni guarda la afiliación del administrador.

También se puede elegir otro archivo de entrada:

```powershell
python .\entrenar_modelo.py --input .\dataset.xlsx --output .\modelo_base.json
```

**Limitación importante:** el libro contiene resultados de una sola elección.
Por ello, este artefacto no ha aprendido tendencias entre elecciones y no es
posible validar su capacidad predictiva para la próxima elección. Sirve como
referencia inicial que debe compararse con un modelo entrenado con varias
elecciones anteriores. En el Excel, las etiquetas de latitud y longitud están
intercambiadas y los decimales aparecen almacenados sin punto; el script los
normaliza para el mapa. El color representa al ganador histórico, no una
predicción ni una probabilidad. El total de votantes registrados mide los
registros de la organización, no el tamaño del electorado ni preferencias de
voto.
El avance frente al resultado anterior es una comparación de cantidades, no
una predicción de votos; un registro no confirma que la persona votará ni por
qué partido.
