package ru.gr05307.database

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ChatMessageRepository : JpaRepository<ChatMessage, Long> {
    fun findByRecipientIsNullOrderByCreatedAtAsc(): List<ChatMessage>

    @Query(
        """
        SELECT m FROM ChatMessage m
        WHERE ((lower(m.author.login) = lower(:u1) AND lower(m.recipient.login) = lower(:u2))
           OR (lower(m.author.login) = lower(:u2) AND lower(m.recipient.login) = lower(:u1)))
        ORDER BY m.createdAt ASC
        """
    )
    fun findDialog(@Param("u1") userA: String, @Param("u2") userB: String): List<ChatMessage>

        @Query(
                """
                SELECT m.author.login, COUNT(m)
                FROM ChatMessage m
                WHERE lower(m.recipient.login) = lower(:recipient)
                    AND m.isRead = false
                GROUP BY m.author.login
                """
        )
        fun countUnreadByRecipient(@Param("recipient") recipient: String): List<Array<Any>>

        @Modifying
        @Query(
                """
                UPDATE ChatMessage m
                SET m.isRead = true
                WHERE lower(m.recipient.login) = lower(:recipient)
                    AND lower(m.author.login) = lower(:author)
                """
        )
        fun markDialogRead(@Param("recipient") recipient: String, @Param("author") author: String): Int
}
