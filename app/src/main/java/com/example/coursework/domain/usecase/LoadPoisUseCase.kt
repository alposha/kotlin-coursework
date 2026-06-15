package com.example.coursework.domain.usecase

import com.example.coursework.domain.model.Poi

class LoadPoisUseCase(
    private val poiRepository: suspend () -> List<Poi>
) {
    suspend operator fun invoke(): List<Poi> {
        return poiRepository()
    }
}
