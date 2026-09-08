package com.simplereminder.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.simplereminder.data.local.ReminderDao
import com.simplereminder.data.local.ReminderDatabase
import com.simplereminder.data.repository.ReminderRepository
import com.simplereminder.data.repository.SyncAwareReminderRepository
import com.simplereminder.data.sync.FirestoreDataSource
import com.simplereminder.notifications.AlarmScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // ── Room ────────────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReminderDatabase =
        Room.databaseBuilder(
            context,
            ReminderDatabase::class.java,
            "simple_reminder.db"
        ).build()

    @Provides
    @Singleton
    fun provideReminderDao(db: ReminderDatabase): ReminderDao =
        db.reminderDao()

    // ── Firebase ────────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideFirestoreDataSource(firestore: FirebaseFirestore): FirestoreDataSource =
        FirestoreDataSource(firestore)

    // ── Repository (Phase 3: sync-aware) ────────────────────────────

    @Provides
    @Singleton
    fun provideReminderRepository(
        dao: ReminderDao,
        alarmScheduler: AlarmScheduler,
        auth: FirebaseAuth,
        firestoreDataSource: FirestoreDataSource
    ): ReminderRepository =
        SyncAwareReminderRepository(dao, alarmScheduler, auth, firestoreDataSource)
}
