package com.example.vybz

import com.example.vybz.viewmodel.VibePlaylistViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class VibePlaylistViewModelTest {

    @Test
    fun testInitialVibeState() {
        val viewModel = VibePlaylistViewModel()
        assertEquals("Foco", viewModel.uiState.value.selectedVibe)
    }

    @Test
    fun testSelectVibeUpdatesState() {
        val viewModel = VibePlaylistViewModel()
        viewModel.selectVibe("Treino")
        assertEquals("Treino", viewModel.uiState.value.selectedVibe)
    }
}
