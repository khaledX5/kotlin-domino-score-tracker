package io.github.khaledx5.dominoscore.review

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewManagerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Opens the store's own review dialog over [Activity]. The app never learns if a review was left. */
fun interface ReviewLauncher {
    suspend fun launch(activity: Activity)
}

/**
 * Google Play's in-app review. It talks to the Play Store app on the phone, so the app itself still
 * needs no internet permission. Without the Play Store (or when Google says no) nothing shows.
 */
class PlayReviewLauncher @Inject constructor(@ApplicationContext context: Context) : ReviewLauncher {

    private val manager = ReviewManagerFactory.create(context)

    override suspend fun launch(activity: Activity) {
        try {
            manager.launchReview(activity, manager.requestReview())
        } catch (error: ReviewException) {
            Log.w(TAG, "The Play review dialog is not available (code ${error.errorCode})", error)
        }
    }

    private companion object {
        const val TAG = "PlayReviewLauncher"
    }
}
