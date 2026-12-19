package com.fieldvisittracker.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.fieldvisittracker.data.*
import dagger.Module
import dagger.Provides
import dagger.Binds
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton fun database(@ApplicationContext context: Context) = Room.databaseBuilder(context, VisitDatabase::class.java, "field-visits.db").addMigrations(VisitDatabase.MIGRATION_1_2).build()
    @Provides fun dao(db: VisitDatabase): VisitDao = db.visitDao()
    @Provides @Singleton fun workManager(@ApplicationContext context: Context) = WorkManager.getInstance(context)
}

@Module @InstallIn(SingletonComponent::class)
abstract class ApiModule {
    @Binds @Singleton abstract fun api(fake: FakeVisitApi): VisitApi
}
