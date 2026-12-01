package com.easycd.nyamnyam.core.data.geo

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.GeoPoint
import com.easycd.nyamnyam.domain.model.Region
import com.easycd.nyamnyam.domain.model.RegionParser
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.port.AddressResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * 좌표와 주소를 서로 바꾼다. Android 기본 Geocoder를 쓴다(키와 비용이 없음).
 * 품질이 모자라면 이 클래스만 네이버나 카카오 주소 API 구현으로 바꾼다(기술서 12장).
 */
class AndroidGeocoderResolver
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val network: NetworkStatus,
    ) : AddressResolver {
        private val geocoder by lazy { Geocoder(context, Locale.KOREA) }

        override suspend fun fromLocation(point: GeoPoint): Outcome<ResolvedAddress> =
            lookup { reverse(point) }
                .let { found ->
                    when (found) {
                        is Outcome.Fail -> found
                        is Outcome.Ok -> {
                            val line = addressLine(found.value)
                            Outcome.Ok(ResolvedAddress(line, withDong(RegionParser.parse(line), found.value), point))
                        }
                    }
                }

        override suspend fun fromAddress(address: String): Outcome<ResolvedAddress> {
            val typed = RegionParser.normalizeAddress(address)
            return when (val found = lookup { forward(address) }) {
                is Outcome.Fail -> found
                is Outcome.Ok -> {
                    val point = GeoPoint(found.value.latitude, found.value.longitude)
                    Outcome.Ok(ResolvedAddress(typed, regionOf(typed, found.value), point))
                }
            }
        }

        /** 적은 주소에 동이 없으면(도로명 주소) Geocoder가 돌려준 지번 주소에서 동을 가져온다. */
        private fun regionOf(
            typed: String,
            found: Address,
        ): Region {
            val fromTyped = RegionParser.parse(typed)
            if (fromTyped.dong.isNotBlank()) return fromTyped
            val fromFound = RegionParser.parse(addressLine(found))
            return if (fromFound.sido == fromTyped.sido && fromFound.sigungu == fromTyped.sigungu) {
                fromTyped.copy(dong = fromFound.dong)
            } else {
                fromTyped
            }
        }

        private suspend fun lookup(block: suspend () -> List<Address>?): Outcome<Address> {
            if (!Geocoder.isPresent() || !network.isOnline()) return Outcome.Fail(AppError.NoNetwork)
            return try {
                val first = withTimeoutOrNull(TIMEOUT_MS) { block() }?.firstOrNull()
                if (first == null) Outcome.Fail(AppError.AddressNotFound) else Outcome.Ok(first)
            } catch (_: IOException) {
                Outcome.Fail(AppError.NoNetwork)
            } catch (_: IllegalArgumentException) {
                Outcome.Fail(AppError.AddressNotFound)
            } catch (e: CancellationException) {
                throw e
            }
        }

        /** Android 13부터는 콜백 방식, 그 아래는 멈추는 방식이라 IO 스레드에서 부른다. */
        @Suppress("DEPRECATION")
        private suspend fun reverse(point: GeoPoint): List<Address>? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                GeocoderApi33.reverse(geocoder, point.lat, point.lng)
            } else {
                withContext(Dispatchers.IO) { geocoder.getFromLocation(point.lat, point.lng, 1) }
            }

        @Suppress("DEPRECATION")
        private suspend fun forward(name: String): List<Address>? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                GeocoderApi33.forward(geocoder, name)
            } else {
                withContext(Dispatchers.IO) { geocoder.getFromLocationName(name, 1) }
            }

        /** 도로명 주소라 동이 비면 Geocoder가 따로 알려 주는 동 이름으로 채운다. */
        private fun withDong(
            region: Region,
            address: Address,
        ): Region {
            if (region.dong.isNotBlank()) return region
            val dong =
                listOfNotNull(address.subLocality, address.thoroughfare).firstOrNull { name ->
                    dongEndings.any(name::endsWith)
                }
            return if (dong == null) region else region.copy(dong = dong)
        }

        private fun addressLine(address: Address): String =
            RegionParser.normalizeAddress(address.getAddressLine(0).orEmpty())

        private companion object {
            const val TIMEOUT_MS = 8_000L
            val dongEndings = listOf("동", "읍", "면", "가")
        }
    }

/** Android 13 이상에서만 있는 콜백 방식. 낮은 버전에서 이 클래스를 읽지 않도록 따로 둔다. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object GeocoderApi33 {
    suspend fun reverse(
        geocoder: Geocoder,
        lat: Double,
        lng: Double,
    ): List<Address>? = suspendCancellableCoroutine { cont -> geocoder.getFromLocation(lat, lng, 1, listener(cont)) }

    suspend fun forward(
        geocoder: Geocoder,
        name: String,
    ): List<Address>? = suspendCancellableCoroutine { cont -> geocoder.getFromLocationName(name, 1, listener(cont)) }

    private fun listener(cont: CancellableContinuation<List<Address>?>) =
        object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) {
                if (cont.isActive) cont.resume(addresses)
            }

            override fun onError(errorMessage: String?) {
                if (cont.isActive) cont.resume(null)
            }
        }
}
