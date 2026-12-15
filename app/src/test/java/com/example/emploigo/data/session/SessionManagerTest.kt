package com.example.emploigo.data.session

import com.example.emploigo.data.account.TestSession
import com.example.emploigo.data.account.session
import com.example.emploigo.domain.account.SessionEndNotice
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SessionManagerTest {
    @Test
    fun `replace garde une session non memorisee hors du disque`() = runTest {
        val testSession = TestSession(remember = false)
        testSession.manager.replace(session(access = "access-2", refresh = "refresh-2"))
        assertNull(testSession.persistent.readRefreshToken())
        assertEquals("access-2", testSession.manager.accessToken())
    }

    @Test
    fun `replace garde une session memorisee sur le disque`() = runTest {
        val testSession = TestSession(remember = true)
        testSession.manager.replace(session(access = "access-2", refresh = "refresh-2"))
        assertEquals("refresh-2", testSession.persistent.readRefreshToken())
    }

    @Test
    fun `endLocally vide la memoire et le stockage, et la notice n'est lue qu'une fois`() = runTest {
        val testSession = TestSession(remember = true)
        val notice = SessionEndNotice.AccountDeletionScheduled(LocalDate.of(2026, 12, 24))

        testSession.manager.endLocally(notice)

        assertFalse(testSession.manager.signedIn.value)
        assertNull(testSession.persistent.readRefreshToken())
        assertNull(testSession.manager.accessToken()) // rien à rafraîchir non plus
        assertEquals(notice, testSession.manager.consumeNotice())
        assertNull(testSession.manager.consumeNotice())
    }
}
