package com.goatfarm.manager
import android.content.Context
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
internal object FarmVault {
 @Synchronized private fun key():SecretKey {
 val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
 return (store.getKey("farm_records_v1",null) as? SecretKey) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").apply{init(KeyGenParameterSpec.Builder("farm_records_v1",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())}.generateKey()
 }
 fun encrypt(value:String):String{val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());return "enc1:"+Base64.encodeToString(c.iv+c.doFinal(value.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)}
 fun decrypt(value:String):String{if(!value.startsWith("enc1:"))return value;val b=Base64.decode(value.substring(5),Base64.NO_WRAP);val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,b.copyOfRange(0,12)));return String(c.doFinal(b.copyOfRange(12,b.size)),Charsets.UTF_8)}
 @Synchronized fun read(context:Context,name:String="records"):String{val p=context.getSharedPreferences("farm_records",0);val raw=p.getString(name,null)?:return "[]";val plain=decrypt(raw);if(!raw.startsWith("enc1:"))check(p.edit().putString(name,encrypt(plain)).commit());return plain}
}
