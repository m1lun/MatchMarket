package com.example.cpen321application.components.deals.model

import com.example.cpen321application.components.posts.model.PostLocation

const val MAX_STARS = 5
const val MAX_COMMENT_LENGTH = 300

enum class DealRole { SELLER, BUYER }

// location is where the post is, with its address; the deal card shows the other user's post on a map.
data class DealPost(val id: String, val category: String, val price: Double?, val photoId: String?, val location: PostLocation?)

data class DealRating(val stars: Int, val comment: String)

// name is blank when the backend has no profile for the user, and in rating responses, which leave it out.
data class OtherUser(val id: String, val name: String, val score: Double?, val ratingCount: Int)

data class Deal(
    val id: String,
    val role: DealRole,
    val agreedPrice: Double,
    val createdAt: String,
    val title: String,
    val listing: DealPost?,
    val request: DealPost?,
    val otherUser: OtherUser,
    val myRating: DealRating?,
    val theirRating: DealRating?
)

// The other user's post, whose location the card shows: their request when the user sold, their listing
// when the user bought. Null when the other user had no post in the deal.
val Deal.otherPost: DealPost?
    get() = if (role == DealRole.SELLER) request else listing

data class DealsPage(val deals: List<Deal>, val nextCursor: String?)

data class RatingResult(val rating: DealRating, val otherUser: OtherUser)

// A rating the backend turned down, e.g. 409 when the deal was already rated.
class RateRejectedException(val code: Int, message: String) : Exception(message)
