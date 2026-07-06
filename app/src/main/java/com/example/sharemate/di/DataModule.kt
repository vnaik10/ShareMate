package com.example.sharemate.di

import com.example.sharemate.data.repo.ExpenseRepository
import com.example.sharemate.data.repo.FriendRepository
import com.example.sharemate.data.repo.NotificationRepository
import com.example.sharemate.data.repo.SpaceInvitationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }

    @Provides
    @Singleton
    fun provideExpenseRepository(): ExpenseRepository {
        return ExpenseRepository()
    }

    @Provides
    @Singleton
    fun provideNotificationRepository(): NotificationRepository {
        return NotificationRepository()
    }

    @Provides
    @Singleton
    fun provideFriendRepository(): FriendRepository {
        return FriendRepository()
    }

    @Provides
    @Singleton
    fun provideSpaceInvitationRepository(): SpaceInvitationRepository {
        return SpaceInvitationRepository()
    }
}
