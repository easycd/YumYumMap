package com.easycd.nyamnyam.core.data.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import com.easycd.nyamnyam.core.data.R
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.ShareContent
import com.easycd.nyamnyam.domain.port.ShareChannel
import com.easycd.nyamnyam.domain.port.ShareIds
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/**
 * 카카오톡으로 보내기. 카카오 SDK 없이 안드로이드 공유를 카카오톡으로 지정해 보낸다(기술서 2장).
 * 카카오톡의 친구 선택 화면이 열리고, 받는 사람은 앱이 없어도 글과 그림을 읽을 수 있다.
 */
class KakaoTalkChannel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ShareChannel {
        override val id: String = ShareIds.CHANNEL_KAKAOTALK
        override val unavailableError: AppError = AppError.KakaoTalkMissing

        override fun isAvailable(): Boolean =
            try {
                context.packageManager.getPackageInfo(KAKAO_PACKAGE, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }

        override suspend fun send(content: ShareContent): Outcome<Unit> {
            val intent =
                Intent(Intent.ACTION_SEND).setPackage(KAKAO_PACKAGE).apply {
                    when (content) {
                        is ShareContent.Text -> {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, content.text)
                        }
                        is ShareContent.Image -> {
                            val uri =
                                FileProvider.getUriForFile(
                                    context,
                                    context.packageName + ".files",
                                    File(content.filePath),
                                )
                            type = "image/jpeg"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    }
                }
            return try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Outcome.Ok(Unit)
            } catch (_: ActivityNotFoundException) {
                Outcome.Fail(AppError.KakaoTalkMissing)
            }
        }

        private companion object {
            const val KAKAO_PACKAGE = "com.kakao.talk"
        }
    }

/** 글로 복사. 문자나 다른 메신저에 붙여 넣어 보낸다. 카카오톡이 없어도 쓸 수 있다. */
class ClipboardChannel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ShareChannel {
        override val id: String = ShareIds.CHANNEL_CLIPBOARD
        override val unavailableError: AppError = AppError.Unknown()

        override fun isAvailable(): Boolean = true

        override suspend fun send(content: ShareContent): Outcome<Unit> {
            val text = (content as? ShareContent.Text)?.text ?: return Outcome.Fail(AppError.Unknown())
            val clipboard =
                context.getSystemService(ClipboardManager::class.java) ?: return Outcome.Fail(AppError.Unknown())
            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.share_chooser), text))
            return Outcome.Ok(Unit)
        }
    }
