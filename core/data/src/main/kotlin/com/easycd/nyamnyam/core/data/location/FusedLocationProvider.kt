package com.easycd.nyamnyam.core.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.core.location.LocationManagerCompat
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.port.LocationProvider
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

/** 현재 위치를 한 번 가져온다. Google Play 서비스의 Fused Location을 쓴다(배터리를 덜 쓰고 정확함). */
class FusedLocationProvider
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LocationProvider {
        private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

        @SuppressLint("MissingPermission") // 권한은 ResolveCurrentAddress가 먼저 확인한다.
        override suspend fun current(): Outcome<GeoPoint> {
            val manager = context.getSystemService(LocationManager::class.java)
            if (manager == null ||
                !LocationManagerCompat.isLocationEnabled(manager)
            ) {
                return Outcome.Fail(AppError.LocationOff)
            }
            return try {
                val token = CancellationTokenSource()
                val fresh =
                    try {
                        withTimeout(
                            TIMEOUT_MS,
                        ) { client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await() }
                    } catch (_: TimeoutCancellationException) {
                        token.cancel()
                        null
                    }
                val location = fresh ?: client.lastLocation.await()
                if (location ==
                    null
                ) {
                    Outcome.Fail(AppError.LocationOff)
                } else {
                    Outcome.Ok(GeoPoint(location.latitude, location.longitude))
                }
            } catch (_: SecurityException) {
                Outcome.Fail(AppError.PermissionDenied(AppPermission.LOCATION))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Fail(AppError.Unknown(e))
            }
        }

        private companion object {
            const val TIMEOUT_MS = 10_000L
        }
    }
