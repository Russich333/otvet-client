package ru.otvet.client.data.network

import com.google.gson.JsonElement
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.IOException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import ru.otvet.client.data.model.*
import java.util.UUID
import java.util.concurrent.TimeUnit

interface OtvetApiService {

    @GET("api/topic/feed")
    suspend fun getNewFeed(
        @Query("limit") limit: Int = 20,
        @Query("pos") pos: Long = 0,
        @Query("dir") dir: Int = 1,
        @Query("storage") storage: String = "main",
        @Query("sort") sort: String = "id",
        @Query("rank") rank: Int = 0
    ): FeedResponse

    @GET("api/topic/feed")
    suspend fun getSpaceFeed(
        @Query("limit") limit: Int = 20,
        @Query("pos") pos: Long = 0,
        @Query("dir") dir: Int = 0,
        @Query("storage") storage: String,
        @Query("sort") sort: String = "id",
        @Query("space") space: String
    ): FeedResponse

    @GET("api/topic/feed")
    suspend fun getSubscriptionsFeed(
        @Query("limit") limit: Int = 20,
        @Query("pos") pos: Long = 0,
        @Query("dir") dir: Int = 0,
        @Query("storage") storage: String = "subscriptions",
        @Query("sort") sort: String = "id"
    ): FeedResponse

    @GET("api/feeds/feed/recommendations")
    suspend fun getRecommendations(
        @Query("scroll_session") scrollSession: String = UUID.randomUUID().toString(),
        @Query("os_name") osName: String = "Android",
        @Query("platform") platform: Int = 1,
        @Query("topic_snippet_type") snippetType: String = "FULL"
    ): FeedResponse

    @GET("api/topic/search")
    suspend fun searchTopics(
        @Query("text") text: String,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("timestamp") timestamp: Int = -86400,
        @Query("sort") sort: String = "date"
    ): FeedResponse

    @GET("api/topic/question/{id}")
    suspend fun getQuestion(
        @Path("id") id: Long,
        @Query("postID") postId: Long = id
    ): QuestionResponse

    @GET("api/topic/answers/{id}")
    suspend fun getAnswers(
        @Path("id") id: Long,
        @Query("inner") inner: Int = 1,
        @Query("limit") limit: Int = 30,
        @Query("dir") dir: Int = 0,
        @Query("sort") sort: String = "id",
        @Query("order_by") orderBy: String = "asc"
    ): AnswersResponse

    @GET("api/topic/answers/{topicId}")
    suspend fun getChildReplies(
        @Path("topicId") topicId: Long,
        @Query("reply_id") replyId: Long,
        @Query("limit") limit: Int = 50,
        @Query("dir") dir: Int = 0,
        @Query("sort") sort: String = "id",
        @Query("order_by") orderBy: String = "asc"
    ): AnswersResponse

    @POST("api/topic/answers")
    suspend fun postAnswer(
        @Header("mt-item-source") itemSource: String = "post",
        @Header("mt-item-source-id") itemSourceId: String,
        @Body body: PostAnswerRequest
    ): Response<SingleAnswerResponse>

    @POST("api/topic/question")
    suspend fun createQuestion(
        @Body body: CreateQuestionRequest
    ): Response<QuestionResponse>

    @Multipart
    @POST("api/pictures/images")
    suspend fun uploadImage(
        @Part file: MultipartBody.Part
    ): Response<ImageUploadResponse>

    @GET("api/topic/spaces")
    suspend fun getSpaces(): SpacesResponse

    @POST("api/topic/question/bookmarks")
    suspend fun toggleBookmark(
        @Body body: BookmarkRequest
    ): SimpleOkResponse

    @POST("api/topic/topics/{id}/{reactionType}")
    suspend fun reactToTopic(
        @Path("id") topicId: Long,
        @Path("reactionType") reactionType: Int,
        @Body body: ReactionRequest
    ): ReactionResponse

    @POST("api/topic/reply/{id}/{reactionType}")
    suspend fun reactToReply(
        @Path("id") replyId: Long,
        @Path("reactionType") reactionType: Int,
        @Body body: ReactionRequest
    ): ReactionResponse

    @POST("api/topic/answers/{id}/best")
    suspend fun markBestAnswer(
        @Path("id") replyId: Long,
        @Body body: BestAnswerRequest
    ): SimpleOkResponse

    @GET("api/notificator/notifications/unread")
    suspend fun getUnreadNotifications(): UnreadResponse

    @GET("api/notificator/notifications")
    suspend fun getNotifications(
        @Query("limit") limit: Int = 30,
        @Query("before") before: Long? = null
    ): Response<JsonElement>

    @POST("api/notificator/notifications/read")
    suspend fun markNotificationsRead(): Response<JsonElement>

    @GET("api/auth/me")
    suspend fun getAuthMe(): Response<JsonElement>

    @GET("api/auth/users/{username}")
    suspend fun getUserProfile(
        @Path("username") username: String
    ): UserProfile

    @GET("api/karma/score/{userId}")
    suspend fun getKarma(
        @Path("userId") userId: Long
    ): KarmaResponse

    @GET("api/topic/profile/{userId}/content/count")
    suspend fun getProfileContentCount(
        @Path("userId") userId: Long
    ): ProfileCountResponse

    @GET("api/topic/subscriptions/{userId}/count")
    suspend fun getSubscriptionsCount(
        @Path("userId") userId: Long
    ): SubscriptionCountResponse

    @GET("api/topic/subscriptions/{userId}/subscribers")
    suspend fun getUserSubscribers(
        @Path("userId") userId: Long,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<JsonElement>

    @GET("api/topic/subscriptions/{userId}/subscriptions")
    suspend fun getUserSubscriptions(
        @Path("userId") userId: Long,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<JsonElement>

    @GET("api/topic/subscriptions/{userId}/subscribed")
    suspend fun isUserSubscribed(
        @Path("userId") userId: Long
    ): SubscribedResponse

    @POST("api/topic/subscriptions/{userId}")
    suspend fun subscribeUser(
        @Path("userId") userId: Long,
        @Body body: Map<String, Any> = emptyMap()
    ): Response<JsonElement>

    @POST("api/topic/subscriptions/{userId}/unsubscribe")
    suspend fun unsubscribeUser(
        @Path("userId") userId: Long,
        @Body body: Map<String, Any> = emptyMap()
    ): Response<JsonElement>

    @GET("api/topic/profile/{userId}/topics")
    suspend fun getUserTopics(
        @Path("userId") userId: Long,
        @Query("userID") userIdQuery: Long = userId,
        @Query("dir") dir: Int = 0,
        @Query("pos") pos: Long = 0,
        @Query("limit") limit: Int = 20
    ): FeedResponse

    @GET("api/topic/profile/{userId}/replies")
    suspend fun getUserReplies(
        @Path("userId") userId: Long,
        @Query("userID") userIdQuery: Long = userId,
        @Query("dir") dir: Int = 0,
        @Query("pos") pos: Long = 0,
        @Query("limit") limit: Int = 20
    ): ProfileRepliesResponse

    @GET("api/topic/bookmarks")
    suspend fun getBookmarks(
        @Query("dir") dir: Int = 0,
        @Query("pos") pos: Long = 0,
        @Query("limit") limit: Int = 20
    ): BookmarksResponse
}

object ApiClient {
    private const val BASE_URL = "https://otvet.mail.ru/"

    private val headerInterceptor = Interceptor { chain ->
        val cookie = SessionManager.getCookie()
        val auth = SessionManager.getAuthorization()
        val csrf = SessionManager.getCsrfToken()
        val reqBuilder = chain.request().newBuilder()
            .header("User-Agent", SessionManager.getUserAgent())
            .header("Referer", "https://otvet.mail.ru/")
            .header("Origin", "https://otvet.mail.ru")
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Sec-Fetch-Site", "same-origin")
            .header("Sec-Fetch-Mode", "cors")
            .header("Sec-Fetch-Dest", "empty")
            .header("mt-lvid", SessionManager.getLvid())

        if (auth.isNotBlank()) {
            reqBuilder.header("Authorization", auth)
        }
        if (csrf.isNotBlank()) {
            reqBuilder.header("X-CSRF-Token", csrf)
        }
        if (cookie.isNotBlank()) {
            reqBuilder.header("Cookie", cookie)
        }
        chain.proceed(reqBuilder.build())
    }

    private val retryInterceptor = Interceptor { chain ->
        val request = chain.request()
        val isSafeRetry = request.method.equals("GET", ignoreCase = true)
        val maxAttempts = if (isSafeRetry) 3 else 1
        var attempt = 0
        var lastError: IOException? = null
        while (attempt < maxAttempts) {
            try {
                return@Interceptor chain.proceed(request)
            } catch (e: IOException) {
                lastError = e
                attempt++
                if (attempt >= maxAttempts) throw e
                try {
                    Thread.sleep(350L * attempt)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw e
                }
            }
        }
        throw lastError ?: IOException("Connection failed")
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(headerInterceptor)
        .addInterceptor(retryInterceptor)
        .retryOnConnectionFailure(true)
        .connectionPool(ConnectionPool(5, 2, TimeUnit.MINUTES))
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    val imageOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val cookie = SessionManager.getCookie()
            val b = chain.request().newBuilder()
                .header("User-Agent", SessionManager.getUserAgent())
                .header("Referer", "https://otvet.mail.ru/")
            if (cookie.isNotBlank()) {
                b.header("Cookie", cookie)
            }
            chain.proceed(b.build())
        }
        .addInterceptor(retryInterceptor)
        .retryOnConnectionFailure(true)
        .connectionPool(ConnectionPool(5, 2, TimeUnit.MINUTES))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val api: OtvetApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OtvetApiService::class.java)
    }
}
