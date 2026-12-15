package com.example.emploigo.ui.login

import com.example.emploigo.R
import com.example.emploigo.data.account.TestSession
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.domain.account.SessionEndNotice
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.ui.auth.AuthMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class LoginViewModelNoticeTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `critere - le message indique la date d'effacement, une seule fois`() {
        val session = TestSession().manager
        session.endLocally(SessionEndNotice.AccountDeletionScheduled(LocalDate.of(2026, 12, 24)))
        val auth = AuthRepository(AuthApi(), session)

        val first = LoginViewModel(auth, session)
        assertEquals(AuthMessage(R.string.login_notice_deletion, "24 décembre 2026"), first.state.value.notice)

        assertNull(LoginViewModel(auth, session).state.value.notice)
    }

    @Test
    fun `critere - apres le lien, la connexion confirme le nouveau mot de passe`() {
        val session = TestSession().manager
        session.endLocally(SessionEndNotice.PasswordReset)
        val vm = LoginViewModel(AuthRepository(AuthApi(), session), session)

        assertEquals(AuthMessage(R.string.login_notice_reset_title), vm.state.value.noticeTitle)
        assertEquals(AuthMessage(R.string.login_notice_reset), vm.state.value.notice)
    }
}
