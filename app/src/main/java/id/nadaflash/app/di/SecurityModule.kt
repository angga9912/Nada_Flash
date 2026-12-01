package id.nadaflash.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import id.nadaflash.app.security.ScreenLockSecretCipher
import id.nadaflash.app.security.SecretCipher
import javax.inject.Singleton

/** Repository meminta [SecretCipher] (antarmuka) agar mudah diganti pada unit test. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {

    @Binds
    @Singleton
    abstract fun bindSecretCipher(impl: ScreenLockSecretCipher): SecretCipher
}
