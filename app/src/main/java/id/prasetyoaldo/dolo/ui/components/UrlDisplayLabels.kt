package id.prasetyoaldo.dolo.ui.components

import androidx.annotation.StringRes
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.UrlContentKind
import id.prasetyoaldo.dolo.domain.model.UrlPlatform

@StringRes
internal fun urlPlatformLabelRes(platform: UrlPlatform?): Int {
    return when (platform) {
        UrlPlatform.TIKTOK -> R.string.url_platform_tiktok
        UrlPlatform.INSTAGRAM -> R.string.url_platform_instagram
        UrlPlatform.FACEBOOK -> R.string.url_platform_facebook
        UrlPlatform.YOUTUBE -> R.string.url_platform_youtube
        UrlPlatform.PINTEREST -> R.string.url_platform_pinterest
        UrlPlatform.X -> R.string.url_platform_x
        UrlPlatform.REDDIT -> R.string.url_platform_reddit
        null -> R.string.url_platform_unknown
    }
}

@StringRes
internal fun urlContentKindLabelRes(kind: UrlContentKind): Int {
    return when (kind) {
        UrlContentKind.VIDEO -> R.string.url_kind_video
        UrlContentKind.SHORT_VIDEO -> R.string.url_kind_short_video
        UrlContentKind.POST -> R.string.url_kind_post
        UrlContentKind.PROFILE -> R.string.url_kind_profile
        UrlContentKind.PIN -> R.string.url_kind_pin
        UrlContentKind.SUBREDDIT_POST -> R.string.url_kind_subreddit_post
        UrlContentKind.SHORT_LINK -> R.string.url_kind_short_link
        UrlContentKind.UNKNOWN -> R.string.url_kind_unknown
    }
}
