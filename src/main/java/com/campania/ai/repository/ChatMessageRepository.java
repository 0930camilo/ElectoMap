package com.campania.ai.repository;

import com.campania.ai.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
	List<ChatMessage> findTop12ByConversation_IdOrderByCreatedAtDesc(Long conversationId);

	List<ChatMessage> findAllByConversation_IdOrderByCreatedAtAsc(Long conversationId);

	@Modifying
	@Query("delete from ChatMessage m where m.conversation.id = :conversationId")
	void deleteByConversationId(@Param("conversationId") Long conversationId);
}
