package gortea.jgmax.musicplayer.app.media.extensions

import android.content.ContentResolver
import android.net.Uri
import java.io.File

fun File.asImageCacheUri(): Uri {
    return Uri.Builder()
        .scheme(ContentResolver.SCHEME_CONTENT)
        .authority("gortea.jgmax.musicplayer")
        .appendPath(this.path)
        .build()
}
