package com.kenji.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kenji.app.di.AppContainer

object KenjiViewModelFactory {

    fun today(container: AppContainer, appContext: Context): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TodayViewModel(
                appContext = appContext.applicationContext,
                todayRepository = container.todayRepository,
                studyRepository = container.studyRepository,
                errorRepository = container.errorRepository,
                settingsDataStore = container.settingsDataStore,
                penOverScreenCalculator = container.penOverScreenCalculator,
                deadlineCalculator = container.deadlineCalculator,
                clock = container.clock
            )
        }
    }

    fun study(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            StudyViewModel(
                studyRepository = container.studyRepository,
                todayRepository = container.todayRepository,
                errorRepository = container.errorRepository,
                clock = container.clock
            )
        }
    }

    fun errors(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ErrorsViewModel(
                errorRepository = container.errorRepository,
                studyRepository = container.studyRepository,
                errorPhotoStorage = container.errorPhotoStorage,
                clock = container.clock
            )
        }
    }

    fun progress(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ProgressViewModel(
                progressRepository = container.progressRepository,
                studyRepository = container.studyRepository,
                todayRepository = container.todayRepository,
                clock = container.clock
            )
        }
    }

    fun settings(container: AppContainer, appContext: Context): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            SettingsViewModel(
                appContext = appContext.applicationContext,
                todayRepository = container.todayRepository,
                settingsDataStore = container.settingsDataStore,
                database = container.database,
                apiClient = container.apiClient,
                syncEngine = container.syncEngine,
                gitHubUpdater = container.gitHubUpdater,
                healthChecker = container.colorOsHealthChecker,
                deadlineAlarmScheduler = container.deadlineAlarmScheduler
            )
        }
    }
}
