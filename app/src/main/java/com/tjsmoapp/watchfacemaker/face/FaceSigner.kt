/*
 * Adapted from Signer.kt in https://github.com/android/androidify (Apache License 2.0).
 * Copyright 2025 The Android Open Source Project.
 */
package com.tjsmoapp.watchfacemaker.face

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.android.apksig.ApkSigner
import com.android.apksig.KeyConfig
import com.android.apksig.util.DataSink
import com.android.apksig.util.DataSource
import com.android.apksig.util.DataSources
import com.android.apksig.util.ReadableDataSink
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Calendar
import java.util.Date
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

/**
 * Signs face APKs with a key kept in the phone's Android KeyStore. Watch Face Push requires all
 * pushed faces to share one signing key that differs from the app's own key.
 */
object FaceSigner {
    private const val KEY_ALIAS = "com.tjsmoapp.watchfacemaker.FaceSigningKey"
    private const val CERT_ALIAS = "com.tjsmoapp.watchfacemaker.FaceCert"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    fun sign(unsignedApk: ByteArray): ByteArray {
        val keyPair = getOrCreateKeyPair()
        val certificate = getOrCreateCertificate(keyPair)
        val signer = ApkSigner.SignerConfig.Builder("CERT", KeyConfig.Jca(keyPair.private), listOf(certificate)).build()
        val sink = InMemoryDataSink()
        ApkSigner.Builder(listOf(signer)).run {
            setInputApk(DataSources.asDataSource(ByteBuffer.wrap(unsignedApk)))
            setOutputApk(sink)
            setV2SigningEnabled(true)
            setV3SigningEnabled(true)
            build()
        }.sign()
        return sink.toByteArray()
    }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun getOrCreateKeyPair(): KeyPair {
        val ks = keyStore()
        if (ks.containsAlias(KEY_ALIAS)) {
            val entry = ks.getEntry(KEY_ALIAS, null) as KeyStore.PrivateKeyEntry
            return KeyPair(entry.certificate.publicKey, entry.privateKey)
        }
        val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
            .build()
        return KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE)
            .apply { initialize(spec) }
            .generateKeyPair()
    }

    private fun getOrCreateCertificate(keyPair: KeyPair): X509Certificate {
        (keyStore().getCertificate(CERT_ALIAS) as? X509Certificate)?.let { return it }
        val now = Date()
        val expiry = Calendar.getInstance().apply { time = now; add(Calendar.YEAR, 25) }.time
        val name = X500Name("CN=Watch Face Maker")
        val holder = JcaX509v3CertificateBuilder(name, BigInteger(64, SecureRandom()), now, expiry, name, keyPair.public)
            .build(JcaContentSignerBuilder("SHA256WithRSA").build(keyPair.private))
        val cert = JcaX509CertificateConverter().getCertificate(holder)
        runCatching { keyStore().setCertificateEntry(CERT_ALIAS, cert) }
        return cert
    }

    private class InMemoryDataSink : ReadableDataSink {
        private val out = java.io.ByteArrayOutputStream()
        private var cached: ByteArray? = null
        private fun bytes(): ByteArray = cached ?: out.toByteArray().also { cached = it }

        override fun consume(buf: ByteArray, offset: Int, length: Int) {
            out.write(buf, offset, length); cached = null
        }

        override fun consume(buf: ByteBuffer) {
            val arr = ByteArray(buf.remaining()); buf.get(arr); consume(arr, 0, arr.size)
        }

        override fun copyTo(offset: Long, size: Int, dest: ByteBuffer) {
            dest.put(bytes(), offset.toInt(), size)
        }

        override fun size(): Long = out.size().toLong()
        override fun feed(offset: Long, size: Long, sink: DataSink) = sink.consume(bytes(), offset.toInt(), size.toInt())
        override fun getByteBuffer(offset: Long, size: Int): ByteBuffer = ByteBuffer.wrap(bytes(), offset.toInt(), size)
        override fun slice(offset: Long, size: Long): DataSource =
            DataSources.asDataSource(ByteBuffer.wrap(bytes(), offset.toInt(), size.toInt()))

        fun toByteArray(): ByteArray = bytes()
    }
}
