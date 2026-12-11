package com.egorroman.studentaccount.data.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.egorroman.studentaccount.data.remote.apiJson
import com.egorroman.studentaccount.data.remote.dto.SessionDto
import com.egorroman.studentaccount.data.remote.toDomain
import com.egorroman.studentaccount.domain.model.Session
import com.egorroman.studentaccount.domain.repository.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidSessionStore(context: Context) : SessionStore {
    private val preferences = context.getSharedPreferences("private_session", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    override suspend fun read(): Session? = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked() }
    }

    override suspend fun replace(session: Session?) = withContext(Dispatchers.IO) {
        mutex.withLock { writeLocked(session) }
    }

    override suspend fun compareAndReplace(expected: Session, replacement: Session?): Boolean =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (readLocked() != expected) return@withLock false
                writeLocked(replacement)
                true
            }
        }

    private fun readLocked(): Session? {
        val encoded = preferences.getString("session", null) ?: return null
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        val dto = apiJson.decodeFromString<SessionDto>(cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString())
        return dto.toDomain()
    }

    private fun writeLocked(session: Session?) {
        val editor = preferences.edit()
        if (session == null) {
            editor.remove("session")
        } else {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val dto = SessionDto(session.accessToken, session.refreshToken, session.expiresAt.toString())
            val encrypted = cipher.doFinal(apiJson.encodeToString(dto).encodeToByteArray())
            check(cipher.iv.size == 12)
            editor.putString("session", Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP))
        }
        check(editor.commit())
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "student-account-session"
        val current = store.getKey(alias, null) as? SecretKey
        if (current != null) return current

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }
}
