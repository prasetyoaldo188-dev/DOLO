package id.prasetyoaldo.dolo.domain.model

enum class MediaFormat(
    val storageValue: String,
    val mediaType: MediaType,
) {
    MP4("mp4", MediaType.VIDEO),
    WEBM("webm", MediaType.VIDEO),
    MOV("mov", MediaType.VIDEO),
    M4V("m4v", MediaType.VIDEO),
    HLS("m3u8", MediaType.VIDEO),
    DASH("mpd", MediaType.VIDEO),
    MP3("mp3", MediaType.AUDIO),
    M4A("m4a", MediaType.AUDIO),
    AAC("aac", MediaType.AUDIO),
    OGG("ogg", MediaType.AUDIO),
    OPUS("opus", MediaType.AUDIO),
    WAV("wav", MediaType.AUDIO),
    FLAC("flac", MediaType.AUDIO),
    JPEG("jpg", MediaType.IMAGE),
    PNG("png", MediaType.IMAGE),
    WEBP("webp", MediaType.IMAGE),
    GIF("gif", MediaType.IMAGE),
    AVIF("avif", MediaType.IMAGE),
    HEIC("heic", MediaType.IMAGE),
    UNKNOWN("unknown", MediaType.UNKNOWN),
}
