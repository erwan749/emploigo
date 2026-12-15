package com.example.emploigo

import com.example.emploigo.data.account.Profile
import com.example.emploigo.data.account.ProfileSource
import com.example.emploigo.ui.components.Avatar
import com.example.emploigo.ui.profile.ProfileEffect
import com.example.emploigo.ui.profile.ProfileIntent
import com.example.emploigo.ui.profile.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Faux compte pour les écrans Paramètres et Mon profil : lecture et changement d'avatar. */
class FakeProfiles(
    var read: Result<Profile>,
    var update: (String) -> Result<Profile> = { Result.success(Profile("Neo", it)) },
) : ProfileSource {
    val sent = mutableListOf<String>()
    override suspend fun profile() = read
    override suspend fun updateAvatar(avatar: String): Result<Profile> {
        sent += avatar
        return update(avatar)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val neo = Profile("Neo", "AVATAR_1")

    @Test
    fun `Mon profil - le pseudo et l'avatar s'affichent`() {
        val vm = ProfileViewModel(FakeProfiles(Result.success(neo)))
        assertEquals(neo, vm.state.value.profile)
        assertFalse(vm.state.value.loading)
        assertFalse(vm.state.value.failed)
    }

    @Test
    fun `Mon profil - sans réseau, message d'erreur puis nouvel essai`() {
        val profiles = FakeProfiles(Result.failure(IOException("hors ligne")))
        val vm = ProfileViewModel(profiles)
        assertTrue(vm.state.value.failed)

        profiles.read = Result.success(neo)
        vm.onIntent(ProfileIntent.Retry)
        assertEquals(neo, vm.state.value.profile)
        assertFalse(vm.state.value.failed)
    }

    @Test
    fun `la bulle ouvre la grille sur l'avatar actuel`() {
        val vm = ProfileViewModel(FakeProfiles(Result.success(neo)))
        vm.onIntent(ProfileIntent.AvatarClicked)
        assertEquals(Avatar.entries.first { it.id == "AVATAR_1" }, vm.state.value.picking)
    }

    @Test
    fun `valider un autre avatar l'envoie et ferme la grille`() {
        val profiles = FakeProfiles(Result.success(neo))
        val vm = ProfileViewModel(profiles)
        val other = Avatar.entries.first { it.id != "AVATAR_1" }
        vm.onIntent(ProfileIntent.AvatarClicked)
        vm.onIntent(ProfileIntent.AvatarPicked(other))
        vm.onIntent(ProfileIntent.ConfirmAvatar)

        assertEquals(listOf(other.id), profiles.sent)
        assertEquals(other.id, vm.state.value.profile?.avatar)
        assertNull(vm.state.value.picking)
    }

    @Test
    fun `valider le même avatar ne fait pas d'appel`() {
        val profiles = FakeProfiles(Result.success(neo))
        val vm = ProfileViewModel(profiles)
        vm.onIntent(ProfileIntent.AvatarClicked)
        vm.onIntent(ProfileIntent.ConfirmAvatar)

        assertTrue(profiles.sent.isEmpty())
        assertNull(vm.state.value.picking)
    }

    @Test
    fun `retour depuis la grille - l'avatar ne change pas`() {
        val profiles = FakeProfiles(Result.success(neo))
        val vm = ProfileViewModel(profiles)
        vm.onIntent(ProfileIntent.AvatarClicked)
        vm.onIntent(ProfileIntent.AvatarPicked(Avatar.entries.last()))
        vm.onIntent(ProfileIntent.PickerClosed)

        assertTrue(profiles.sent.isEmpty())
        assertEquals("AVATAR_1", vm.state.value.profile?.avatar)
        assertNull(vm.state.value.picking)
    }

    @Test
    fun `avatar au hasard - jamais le même que celui affiché`() {
        val vm = ProfileViewModel(FakeProfiles(Result.success(neo)))
        vm.onIntent(ProfileIntent.AvatarClicked)
        val before = vm.state.value.picking
        repeat(20) {
            vm.onIntent(ProfileIntent.RandomAvatar)
            assertNotEquals(before, vm.state.value.picking)
            vm.onIntent(ProfileIntent.AvatarPicked(before!!))
        }
    }

    @Test
    fun `échec d'enregistrement - la grille reste ouverte avec un message`() = runTest {
        val profiles = FakeProfiles(Result.success(neo), update = { Result.failure(IOException("hors ligne")) })
        val vm = ProfileViewModel(profiles)
        val other = Avatar.entries.first { it.id != "AVATAR_1" }
        vm.onIntent(ProfileIntent.AvatarClicked)
        vm.onIntent(ProfileIntent.AvatarPicked(other))
        vm.onIntent(ProfileIntent.ConfirmAvatar)

        assertEquals(ProfileEffect.AvatarNotSaved, vm.effects.first())
        assertEquals(other, vm.state.value.picking)
        assertEquals("AVATAR_1", vm.state.value.profile?.avatar)
        assertFalse(vm.state.value.saving)
    }
}
