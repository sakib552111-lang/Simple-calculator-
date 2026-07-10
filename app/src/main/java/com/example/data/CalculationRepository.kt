package com.example.data

import kotlinx.coroutines.flow.Flow

class CalculationRepository(private val calculationDao: CalculationDao) {
    val allCalculations: Flow<List<Calculation>> = calculationDao.getAllCalculations()

    suspend fun insert(calculation: Calculation) {
        calculationDao.insertCalculation(calculation)
    }

    suspend fun clearAll() {
        calculationDao.clearHistory()
    }

    suspend fun delete(id: Int) {
        calculationDao.deleteCalculation(id)
    }
}
