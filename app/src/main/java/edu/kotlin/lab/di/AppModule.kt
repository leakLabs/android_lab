package edu.kotlin.lab.di

import edu.kotlin.lab.NoteRepository
import edu.kotlin.lab.NoteViewModel
import edu.kotlin.lab.RetrofitClient
import edu.kotlin.lab.db.NoteDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { NoteDatabase.getInstance(androidContext()) }
    single { get<NoteDatabase>().noteDao() }
    single { RetrofitClient.noteApiService }
    single { NoteRepository(get(), get()) }
    viewModel { NoteViewModel(get()) }
}
