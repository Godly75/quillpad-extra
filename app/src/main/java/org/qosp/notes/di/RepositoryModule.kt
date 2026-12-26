package org.qosp.notes.di

import org.koin.core.module.dsl.singleOf
import org.koin.android.ext.koin.androidContext
import org.qosp.notes.data.history.NoteHistoryStore
import org.koin.dsl.bind
import org.koin.dsl.module
import org.qosp.notes.data.repo.IdMappingRepository
import org.qosp.notes.data.repo.NoteRepository
import org.qosp.notes.data.repo.NoteRepositoryImpl
import org.qosp.notes.data.repo.NotebookRepository
import org.qosp.notes.data.repo.ReminderRepository
import org.qosp.notes.data.repo.TagRepository

object RepositoryModule {

    val repoModule = module {
        includes(DatabaseModule.dbModule)

        single { NoteHistoryStore(androidContext()) }
        singleOf(::NoteRepositoryImpl) bind NoteRepository::class
        singleOf(::ReminderRepository)
        singleOf(::NotebookRepository)
        singleOf(::TagRepository)
        singleOf(::IdMappingRepository)
    }
}
