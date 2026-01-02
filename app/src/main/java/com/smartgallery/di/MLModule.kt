package com.smartgallery.di

import com.smartgallery.ml.MLModelProvider
import com.smartgallery.ml.PlaceholderMLProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MLModule {

    @Binds
    @Singleton
    abstract fun bindMLModelProvider(
        placeholderMLProvider: PlaceholderMLProvider
    ): MLModelProvider
}

