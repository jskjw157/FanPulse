package com.aos.fanpulse.data.repository

import com.aos.fanpulse.data.mapper.toDomain
import com.aos.fanpulse.data.remote.apiservice.ChartsApiService
import com.aos.fanpulse.data.remote.dto.BaseResponse
import com.aos.fanpulse.domain.model.ChartDetail
import com.aos.fanpulse.domain.model.ChartHistoryResponse
import com.aos.fanpulse.domain.repository.ChartsRepository
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

class ChartsRepositoryImpl @Inject constructor(
    private val apiService: ChartsApiService
) : ChartsRepository {
    override suspend fun getChartDetail(chartId: String): ChartDetail =
        apiService.getChartDetail(chartId).requireChartData().toDomain()

    override suspend fun getLatestChart(chartType: String): ChartDetail =
        apiService.getLatestChart(chartType).requireChartData().toDomain()

    override suspend fun getChartHistory(
        chartType: String,
        startDate: String,
        endDate: String
    ): ChartHistoryResponse =
        apiService.getChartHistory(chartType, startDate, endDate).requireChartData().toDomain()

    override suspend fun getChartByDate(chartType: String, date: String): ChartDetail =
        apiService.getChartByDate(chartType, date).requireChartData().toDomain()

    private fun <T : Any> Response<BaseResponse<T?>>.requireChartData(): T {
        if (!isSuccessful) throw HttpException(this)
        val response = checkNotNull(body()) { "차트 응답이 비어 있습니다." }
        check(response.success) { "차트 조회에 실패했습니다." }
        return checkNotNull(response.data) { "차트 응답에 데이터가 없습니다." }
    }
}
