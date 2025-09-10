package iz.est.mkao.agroweather.presentation.news

import iz.est.mkao.agroweather.data.model.NewsArticle
import iz.est.mkao.agroweather.presentation.state.UiError

data class NewsUiState(
    val news: List<NewsArticle> = emptyList(),
    val isLoading: Boolean = false,
    val error: UiError? = null,
)