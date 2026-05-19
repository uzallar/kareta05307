package ru.gr05307.database

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MessageService(
    private val messageRepository: ChatMessageRepository,
    private val userRepository: UserRepository,
) {
    @Transactional
    fun saveMessage(authorLogin: String, recipientLogin: String?, content: String): ChatMessage? {
        val author = userRepository.findByLogin(authorLogin) ?: return null
        val recipient = recipientLogin?.let { userRepository.findByLogin(it) }
        return messageRepository.save(ChatMessage(author, recipient, content, false))
    }

    fun getGeneralHistory(): List<ChatMessage> =
        messageRepository.findByRecipientIsNullOrderByCreatedAtAsc()

    fun getDialogHistory(userA: String, userB: String): List<ChatMessage> =
        messageRepository.findDialog(userA, userB)

    fun getUnreadCounts(recipientLogin: String): Map<String, Int> {
        return messageRepository.countUnreadByRecipient(recipientLogin).associate { row ->
            val author = row[0] as String
            val count = (row[1] as Number).toInt()
            author to count
        }
    }

    @Transactional
    fun markDialogRead(recipientLogin: String, authorLogin: String) {
        messageRepository.markDialogRead(recipientLogin, authorLogin)
    }
}
