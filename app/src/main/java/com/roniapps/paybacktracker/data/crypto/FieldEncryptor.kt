package com.roniapps.paybacktracker.data.crypto

interface FieldEncryptor {
    fun encrypt(plainText: String?): String?
    fun decrypt(cipherText: String?): String?
}
