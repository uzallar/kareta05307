package ru.gr05307.database

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest

@Service
@Transactional(readOnly = true)
class UserService(
    private val userRepository: UserRepository
) {
    fun findByLogin(login: String): User? = userRepository.findByLogin(login)

    fun findAllUsers(): List<User> = userRepository.findAll()

    @Transactional
    fun registerUser(login: String, rawPassword: String): User {
        val hash = hashPassword(rawPassword)
        return userRepository.save(User(login, hash))
    }

    @Transactional
    fun verifyOrSetPassword(login: String, rawPassword: String): Boolean {
        val user = userRepository.findByLogin(login) ?: return false
        val existingHash = user.passwordHash
        val incomingHash = hashPassword(rawPassword)
        if (existingHash.isBlank()) {
            user.passwordHash = incomingHash
            userRepository.save(user)
            return true
        }
        return existingHash == incomingHash
    }

    private fun hashPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
