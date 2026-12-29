package com.example.core

import android.content.Context
import com.example.R
import com.example.data.auth.AuthRepository
import com.example.data.auth.FirebaseAuthRepositoryImpl
import com.example.data.repository.CmmsRepository
import com.example.util.ConnectivityMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Lightweight manual DI container (no annotation-processor/Hilt overhead)
 * bound strictly to the provisioned named Firestore database resource.
 */
object AppModule {

    fun provideFirebaseAuth(): FirebaseAuth = Firebase.auth

    fun provideFirestore(context: Context): FirebaseFirestore {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    fun provideAuthRepository(context: Context): AuthRepository {
        val appCtx = context.applicationContext
        return FirebaseAuthRepositoryImpl(
            auth = provideFirebaseAuth(),
            firestore = provideFirestore(appCtx),
            appContext = appCtx,
        )
    }

    fun provideCmmsRepository(context: Context): CmmsRepository {
        val appCtx = context.applicationContext
        return CmmsRepository(
            db = provideFirestore(appCtx),
            auth = provideFirebaseAuth(),
        )
    }

    fun provideConnectivityMonitor(context: Context): ConnectivityMonitor {
        return ConnectivityMonitor(context.applicationContext)
    }
}
