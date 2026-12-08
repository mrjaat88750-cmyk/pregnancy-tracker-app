package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.local.ThemeMode
import com.example.data.model.AppCategory
import com.example.data.model.NotificationType
import com.example.data.model.PackStatus
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.TrustLevel
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GuideStepCopy(
    val title: String,
    val subtitle: String
)

data class FaqCopy(
    val question: String,
    val answer: String
)

data class SectionCopy(
    val heading: String,
    val body: String
)

data class AppCoreStrings(
    val appName: String,
    val appTagline: String,
    val appSubtitle: String,
    val navHome: String,
    val navGroups: String,
    val navMyApps: String,
    val navProfile: String,
    val back: String,
    val cancel: String,
    val close: String,
    val copy: String,
    val copied: String,
    val delete: String,
    val retry: String,
    val selected: String,
    val signOut: String,
    val errorGeneric: String,
    val allApps: String,
    val byDeveloperFormat: String,
    val loadingProfile: String,
    val loadingData: String,
    val unlimitedLabel: String,
    val verifiedCleanDev: String,
    val verifiedCleanDevShort: String,
    val catGames: String,
    val catEducation: String,
    val catTools: String,
    val catProductivity: String,
    val catEntertainment: String,
    val catOther: String,
    val statusWaiting: String,
    val statusReady: String,
    val statusActive: String,
    val statusCompleted: String,
    val statusCancelled: String,
    val statusPublished: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val trustNewcomer: String,
    val trustReliable: String,
    val trustTrusted: String,
    val trustGuardian: String,
    val chooseLanguageTitle: String,
    val chooseLanguageSubtitle: String,
    val searchLanguageHint: String,
    val continueBtn: String,
    val applyLanguageBtn: String,
    val skipBtn: String,
    val getStartedBtn: String,
    val onboardingPage1Title: String,
    val onboardingPage1Desc: String,
    val onboardingPage2Title: String,
    val onboardingPage2Desc: String,
    val onboardingPage3Title: String,
    val onboardingPage3Desc: String,
    val welcomeTitle: String,
    val authFeature1Title: String,
    val authFeature1Desc: String,
    val authFeature2Title: String,
    val authFeature2Desc: String,
    val authFeature3Title: String,
    val authFeature3Desc: String,
    val signInWithGoogle: String,
    val signingIn: String,
    val privacyPolicy: String,
    val termsAndConditions: String,
    val ageRequirementNote: String,
    val completeProfileTitle: String,
    val signedInAsFormat: String,
    val displayNameLabel: String,
    val defaultDeveloperName: String,
    val bioLabel: String,
    val bioPlaceholder: String,
    val ageConfirmCheckbox: String,
    val privacyConfirmCheckbox: String,
    val privacyShortLink: String,
    val termsShortLink: String,
    val createProfileBtn: String,
    val useDifferentAccountBtn: String,
    val failedSaveProfile: String,
    val firebaseSetupTitle: String,
    val firebaseSetupSubtitle: String,
    val missingConfigTitle: String,
    val firebaseSetupStepsText: String,
    val recheckFirebaseBtn: String,
    val wizardStepCounterFormat: String,
    val wizardIntroTitle: String,
    val wizardIntroSubtitle: String,
    val wizardIntroBenefit1: String,
    val wizardIntroBenefit2: String,
    val wizardIntroBenefit3: String,
    val wizardIntroRequiredTitle: String,
    val wizardIntroRequiredBody: String,
    val wizardIntroCta: String,
    val wizardStep1Title: String,
    val wizardStep1WhyTitle: String,
    val wizardStep1WhyBody: String,
    val wizardStep1HowTitle: String,
    val wizardStep1HowStep1: String,
    val wizardStep1HowStep2: String,
    val wizardStep1HowStep3: String,
    val wizardStep1DiagramHeader: String,
    val wizardStep1DiagramCaption: String,
    val wizardStep1SignedInTitle: String,
    val wizardStep1SignedInHint: String,
    val wizardStep1FallbackAccount: String,
    val wizardStep1Cta: String,
    val wizardStep2Title: String,
    val wizardStep2Subtitle: String,
    val wizardTutorialBadge: String,
    val wizardTutorialTitle: String,
    val wizardTutorialSubtitle: String,
    val wizardWatchTutorialBtn: String,
    val wizardWatchedCheckbox: String,
    val wizardGroupCardTitle: String,
    val wizardGroupCardSubtitle: String,
    val wizardOpenJoinGroupBtn: String,
    val wizardJoinedGroupCheckbox: String,
    val wizardStep2Cta: String,
    val wizardStep2UnlockHint: String,
    val wizardStep3Title: String,
    val wizardStep3Subtitle: String,
    val wizardGroupEmailLabel: String,
    val wizardHowToAddTitle: String,
    val wizardZoomHint: String,
    val wizardStepNumberFormat: String,
    val wizardGuideSteps: List<GuideStepCopy>,
    val wizardStep3Cta: String,
    val wizardFinalStepBadge: String,
    val wizardStep4Title: String,
    val wizardWrongEmailTitle: String,
    val wizardWrongEmailPreviewTitle: String,
    val wizardWrongEmailSubtitle: String,
    val wizardFixAccordionTitle: String,
    val wizardFixStep1: String,
    val wizardFixStep2: String,
    val wizardFixStep3: String,
    val wizardSameEmailCheckbox: String,
    val wizardReadyBanner: String,
    val wizardStartTestingCta: String,
    val wizardCompleteError: String,
    val quickAppsTitle: String,
    val quickAppsSubtitle: String,
    val notificationsDesc: String,
    val todayCounterFormat: String,
    val earlyBirdBannerFormat: String,
    val searchAppsHint: String,
    val loadingQuickApps: String,
    val noListedAppsTitle: String,
    val noListedAppsSubtitle: String,
    val addAppToLibrary: String,
    val yourAppBadge: String,
    val alreadyTestedBadge: String,
    val testedSummaryFormat: String
)

data class AppAppsStrings(
    val testedShortFormat: String,
    val activeFor7Days: String,
    val listingExpired: String,
    val expiresInDaysFormat: String,
    val expiresInHoursFormat: String,
    val noDescriptionProvided: String,
    val testerProgressLabel: String,
    val listingWindowLabel: String,
    val testCredentialsTitle: String,
    val emailUsernameLabel: String,
    val passwordLabel: String,
    val testEmailCopied: String,
    val testPasswordCopied: String,
    val openPlayStore: String,
    val viewFullAppDetails: String,
    val sparksEarnedTitle: String,
    val sparksEarnedBodyFormat: String,
    val sparksEarnedKeepNote: String,
    val awesomeBtn: String,
    val quickAppsDiscoveryTitle: String,
    val searchByAppOrDev: String,
    val loadingValidApps: String,
    val noAppsFoundTitle: String,
    val noAppsFoundSubtitle: String,
    val submitAppBtn: String,
    val volunteersOpenFormat: String,
    val viewDetailsBtn: String,
    val appDetailsTitle: String,
    val loadingAppDetails: String,
    val appNotFoundTitle: String,
    val appNotFoundSubtitle: String,
    val nothingToShowYet: String,
    val setupDaySubtitle: String,
    val aboutThisApp: String,
    val testingNotesFormat: String,
    val installedByUserFormat: String,
    val memberAppFallbackFormat: String,
    val developerBtn: String,
    val reportBtn: String,
    val volunteerFeedbackTitle: String,
    val loadingFeedback: String,
    val noFeedbackYetTitle: String,
    val noFeedbackYetSubtitle: String,
    val dayNumberFormat: String,
    val functionalityFormat: String,
    val usabilityFormat: String,
    val bugsFormat: String,
    val suggestionsFormat: String,
    val playStoreShort: String,
    val blueTickBtn: String,
    val verifyGroupInstallBtn: String,
    val installForBlueTickWarningFormat: String,
    val blueTickVerifiedBannerFormat: String,
    val unableVerifyInstall: String,
    val verifiedRewardBadge: String,
    val openInPlayStore: String,
    val threeStepHeader: String,
    val step1InstallTitle: String,
    val verifyInstallBtn: String,
    val appInstalledBadge: String,
    val step2Use30sTitle: String,
    val openAppBtn: String,
    val activeSecondsLeftFormat: String,
    val used30sBadge: String,
    val step3ReviewTitle: String,
    val leaveHonestReviewBtn: String,
    val claim20SparksBtn: String,
    val myAppsTitle: String,
    val singleAppWord: String,
    val pluralAppsWord: String,
    val addAppBtn: String,
    val loadingYourApps: String,
    val noAppsAddedTitle: String,
    val noAppsAddedSubtitle: String,
    val addYourAppBtn: String,
    val listedBadge: String,
    val notListedBadge: String,
    val testersPlanFormat: String,
    val listAppBtn: String,
    val detailsBtn: String,
    val manageBtn: String,
    val notInQueue: String,
    val queueStatusLabel: String,
    val testersLabel: String,
    val planLabel: String,
    val listingStatusLabel: String,
    val listedInQuickApps: String,
    val listInQuickApps: String,
    val openLinkBtn: String,
    val editAppBtn: String,
    val viewFullDetailsBtn: String,
    val deleteAppBtn: String,
    val listOnHomeTitle: String,
    val publishForTestersFormat: String,
    val twelveTesterListing: String,
    val adminFreeBadge: String,
    val coinsCostBadgeFormat: String,
    val planFeature1: String,
    val planFeature2: String,
    val planFeature3: String,
    val planFeature4: String,
    val needCoinsHintFormat: String,
    val listOnHomeAdminBtn: String,
    val listOnHomeCostBtnFormat: String,
    val comingSoonBadge: String,
    val basicPlanTitle: String,
    val basicPlanFeatures: List<String>,
    val premiumPlanTitle: String,
    val premiumPlanFeatures: List<String>,
    val deleteAppTitleFormat: String,
    val deleteAppBody: String,
    val editAppTitle: String,
    val addAppLibraryTitle: String,
    val iconLabel: String,
    val appNameLabel: String,
    val appNameHint: String,
    val developerNameLabel: String,
    val developerNameHint: String,
    val playStoreUrlLabel: String,
    val playStoreUrlHint: String,
    val playStoreUrlError: String,
    val playStoreUrlValidFormat: String,
    val playStoreUrlHelper: String,
    val descriptionLabel: String,
    val descriptionPlaceholder: String,
    val requiresLoginTitle: String,
    val requiresLoginSubtitle: String,
    val testEmailLabel: String,
    val testPasswordLabel: String,
    val testPasswordHint: String,
    val watchTutorialBannerTitle: String,
    val watchTutorialBannerSubtitle: String,
    val playConsoleSetupCheckbox: String,
    val saveChangesBtn: String,
    val addAppSubmitBtn: String,
    val formErrAppName: String,
    val formErrDevName: String,
    val formErrPlayUrl: String,
    val formErrLoginCreds: String,
    val formErrRequired: String,
    val groupsTitle: String,
    val groupsSubtitle: String,
    val joinGroupTab: String,
    val myGroupsTab: String,
    val loadingQueue: String,
    val yourGroupAwaits: String,
    val firstToJoinFormat: String,
    val joinedSpotsFormat: String,
    val nextGroupForming: String,
    val autoPlacedNote: String,
    val yourBalanceFormat: String,
    val viewFormingGroupFormat: String,
    val joinGroupAdminFree: String,
    val joinGroupCostFormat: String,
    val howGroupsWorkTitle: String
)

data class AppGroupsStrings(
    val groupStep1: String,
    val groupStep2: String,
    val groupStep3: String,
    val groupStep4: String,
    val groupRulesTitle: String,
    val joinCostLabel: String,
    val groupCompleteLabel: String,
    val dayMissedLabel: String,
    val leftEarlyLabel: String,
    val loadingYourGroups: String,
    val noActiveGroupsTitle: String,
    val noActiveGroupsSubtitle: String,
    val joinAGroupBtn: String,
    val selectYourAppTitle: String,
    val addAppBeforeGroupMsg: String,
    val groupPickerAdminDesc: String,
    val groupPickerCostDesc: String,
    val joinAdminFreeShort: String,
    val joinCostShort: String,
    val packIdFormat: String,
    val cycle14DayFormat: String,
    val volunteerTestersFormat: String,
    val startsAtDevsFormat: String,
    val youAreMember: String,
    val openForVolunteers: String,
    val openPackBtn: String,
    val viewJoinBtn: String,
    val devsCountFormat: String,
    val daysCountFormat: String,
    val groupCompletedFormat: String,
    val groupCancelledStatus: String,
    val groupSetupPhaseStatus: String,
    val groupActiveStatus: String,
    val groupFormingStatus: String,
    val viewGroupBtn: String,
    val groupDetailsTitle: String,
    val loadingGroupDetails: String,
    val groupNotFoundTitle: String,
    val groupNotFoundSubtitle: String,
    val mutualGroupSubtitleFormat: String,
    val devsLabel: String,
    val durationLabel: String,
    val toJoinLabel: String,
    val openBtn: String,
    val groupChatBtn: String,
    val joinGroupSpotsLeftFormat: String,
    val dailyCheckinCompletedFormat: String,
    val dailyCheckinDayFormat: String,
    val cancelGroupBtn: String,
    val setupDayStartsIn: String,
    val todayEndsIn: String,
    val dayOfTotalFormat: String,
    val todaysWorkTitle: String,
    val todaysWorkSubtitle: String,
    val installedCountBadgeFormat: String,
    val yourAppInGroupTitle: String,
    val devsOpenedTodayFormat: String,
    val testedByUserFormat: String,
    val daysDoneLabel: String,
    val missedLabel: String,
    val blueTicksLabel: String,
    val groupMembersHeaderFormat: String,
    val waitingForMembersTitle: String,
    val waitingForMembersSubtitle: String,
    val removedBadge: String,
    val activeTickBadge: String,
    val peerBlueTicksFormat: String,
    val leavingPenaltiesTitle: String,
    val leavingPenaltiesBodyFormat: String,
    val leaveGroupBtn: String,
    val testingTimelineTitleFormat: String,
    val fourteenDayRuleHint: String,
    val checkedInStatus: String,
    val todayCheckinStatus: String,
    val missedPenaltyStatus: String,
    val upcomingStatus: String,
    val dayDateFormat: String,
    val feedbackLoggedBadge: String,
    val complianceNoticeFormat: String,
    val dailyCheckinAppsTitle: String,
    val testedRewardProgressFormat: String,
    val installedVerifiedMsg: String,
    val tapTestVerifyMsg: String,
    val testBtn: String,
    val logDayFeedbackFormat: String,
    val leaveActiveGroupTitle: String,
    val leaveActiveGroupBodyFormat: String,
    val leavingBtn: String,
    val volunteerAgreementTitle: String,
    val volunteerAgreementBodyFormat: String,
    val acceptAgreementCheckbox: String,
    val joiningBtn: String,
    val joinGroupPlain: String,
    val dailyCheckinTopBarFormat: String,
    val preparingCheckin: String,
    val packNotFound: String,
    val dayCheckinRecordedFormat: String,
    val dayAlreadyCompletedFormat: String,
    val checkinEarnedCoinsFormat: String,
    val checkinCompletedThanksFormat: String,
    val checkinDuplicateNote: String,
    val backToTimelineBtn: String,
    val appDayFormat: String,
    val todaysInstructionsLabel: String,
    val honestFeedbackNotice: String,
    val functionalityInputLabel: String,
    val functionalityInputHint: String,
    val usabilityInputLabel: String,
    val usabilityInputHint: String,
    val bugsInputLabel: String,
    val bugsInputHint: String,
    val suggestionsInputLabel: String,
    val suggestionsInputHint: String,
    val voluntaryCheckinCheckbox: String,
    val submitDayCheckinFormat: String,
    val testingReportTitle: String,
    val activePacksLabel: String,
    val checkInsLabel: String,
    val feedbackSentLabel: String,
    val missedDaysLabel: String,
    val overallConsistencyLabel: String,
    val cycleActivityGridTitle: String,
    val cycleActivityGridSubtitle: String,
    val checkinDistributionTitle: String,
    val dailyCheckinHistoryTitle: String,
    val noCheckinsTitle: String,
    val noCheckinsSubtitle: String,
    val dayShortPrefix: String,
    val profileTitle: String,
    val coinsLabel: String,
    val trustLabel: String,
    val joinedLabel: String,
    val completedShortLabel: String,
    val googleGroupSetupTitle: String,
    val googleGroupSetupSubtitleFormat: String,
    val openGoogleGroupBtn: String,
    val editProfileLabel: String,
    val changeLanguageLabel: String,
    val sparksHistoryLabel: String,
    val trustScoreDetailsLabel: String,
    val testingReportLabel: String,
    val notificationsLabel: String,
    val settingsLabel: String,
    val privacyPolicyLabel: String,
    val termsConditionsLabel: String
)

data class AppSocialStrings(
    val communityGuidelinesLabel: String,
    val faqLabel: String,
    val contactSupportLabel: String,
    val reportIssueLabel: String,
    val logoutLabel: String,
    val deleteAccountDataLabel: String,
    val deleteAccountDialogTitle: String,
    val deleteAccountDialogBody: String,
    val deletePermanentlyBtn: String,
    val deletingBtn: String,
    val editProfileTitle: String,
    val userIdPrefixFormat: String,
    val displayNameReqLabel: String,
    val devBioLabel: String,
    val avatarUrlLabel: String,
    val saveProfileChangesBtn: String,
    val appearanceTitle: String,
    val allLanguagesBtn: String,
    val notificationPrefsTitle: String,
    val notifyMaster: String,
    val notifyNewPacks: String,
    val notifyMembership: String,
    val notifyStarting: String,
    val notifyDaily: String,
    val notifyFeedback: String,
    val notifyCompleted: String,
    val notifySecurity: String,
    val privacySafetyTitle: String,
    val hideBioSwitch: String,
    val blockedUsersTitle: String,
    val deleteDataBtn: String,
    val deleteDataDialogTitle: String,
    val deleteDataDialogBody: String,
    val confirmDeleteBtn: String,
    val sparksBalanceHistoryTitle: String,
    val availableSparksLabel: String,
    val adminActiveSummaryFormat: String,
    val userSparksSummaryFormat: String,
    val aboutSparksTitle: String,
    val aboutSparksBody: String,
    val earnedSparksLedgerTitle: String,
    val loadingSparksLedger: String,
    val noSparksTxTitle: String,
    val noSparksTxSubtitle: String,
    val trustScoreScreenTitle: String,
    val currentTrustScoreLabel: String,
    val packsStatsFormat: String,
    val scoringRulesTitle: String,
    val scoringRulesList: List<String>,
    val trustHistoryTitle: String,
    val loadingTrustHistory: String,
    val noTrustEventsTitle: String,
    val noTrustEventsSubtitle: String,
    val scorePrefixFormat: String,
    val markAllReadBtn: String,
    val notifFilterAll: String,
    val notifFilterSparks: String,
    val notifFilterGroups: String,
    val enablePushPrompt: String,
    val allowBtn: String,
    val loadingNotifications: String,
    val allCaughtUpTitle: String,
    val allCaughtUpAllSubtitle: String,
    val allCaughtUpFilterFormat: String,
    val packGroupChatTitle: String,
    val chatMutedNotice: String,
    val chatRulesNotice: String,
    val loadingMessages: String,
    val startConversationTitle: String,
    val startConversationSubtitle: String,
    val systemAlertLabel: String,
    val youLabel: String,
    val reportMessageBtn: String,
    val blockUserFormat: String,
    val shareNotesHint: String,
    val packMembersCountFormat: String,
    val memberCheckinsFormat: String,
    val installedCountShortFormat: String,
    val communityMemberTitle: String,
    val loadingMemberProfile: String,
    val profileUnavailableTitle: String,
    val profileUnavailableSubtitle: String,
    val packsJoinedLabel: String,
    val reportUserBtn: String,
    val blockUserBtn: String,
    val userBlockedFormat: String,
    val faqTitle: String,
    val faqItems: List<FaqCopy>,
    val guidelinesSections: List<SectionCopy>,
    val privacySections: List<SectionCopy>,
    val termsSections: List<SectionCopy>,
    val contactSupportTitle: String,
    val humanSupportTitle: String,
    val humanSupportBody: String,
    val supportEmailLine: String,
    val emailSupportTeamBtn: String,
    val submitSafetyReportBtn: String,
    val reportIssueTitle: String,
    val reportInfoBanner: String,
    val reportSuccessBanner: String,
    val whatReportingLabel: String,
    val reasonLabel: String,
    val referenceIdLabel: String,
    val detailsReviewLabel: String,
    val detailsReviewHint: String,
    val submitReportReviewBtn: String,
    val yourSubmittedReportsTitle: String,
    val loadingReports: String,
    val noSubmittedReports: String,
    val queuedReviewBadge: String,
    val blockedUsersEmptyTitle: String,
    val blockedUsersEmptySubtitle: String,
    val loadingBlockedUsers: String,
    val blockedDateFormat: String,
    val unblockBtn: String,
    val reportTargetApp: String,
    val reportTargetBrokenUrl: String,
    val reportTargetChat: String,
    val reportTargetUser: String,
    val reportTargetOther: String,
    val reportReasonBroken: String,
    val reportReasonSpam: String,
    val reportReasonFake: String,
    val reportReasonHarassment: String,
    val reportReasonPrivacy: String,
    val notifTypeMap: Map<NotificationType, String>
)

data class AppStrings(
    val core: AppCoreStrings,
    val apps: AppAppsStrings,
    val groups: AppGroupsStrings,
    val social: AppSocialStrings
) {
    val appName: String get() = core.appName
    val appTagline: String get() = core.appTagline
    val appSubtitle: String get() = core.appSubtitle
    val navHome: String get() = core.navHome
    val navGroups: String get() = core.navGroups
    val navMyApps: String get() = core.navMyApps
    val navProfile: String get() = core.navProfile
    val back: String get() = core.back
    val cancel: String get() = core.cancel
    val close: String get() = core.close
    val copy: String get() = core.copy
    val copied: String get() = core.copied
    val delete: String get() = core.delete
    val retry: String get() = core.retry
    val selected: String get() = core.selected
    val signOut: String get() = core.signOut
    val errorGeneric: String get() = core.errorGeneric
    val allApps: String get() = core.allApps
    val byDeveloperFormat: String get() = core.byDeveloperFormat
    val loadingProfile: String get() = core.loadingProfile
    val loadingData: String get() = core.loadingData
    val unlimitedLabel: String get() = core.unlimitedLabel
    val verifiedCleanDev: String get() = core.verifiedCleanDev
    val verifiedCleanDevShort: String get() = core.verifiedCleanDevShort
    val catGames: String get() = core.catGames
    val catEducation: String get() = core.catEducation
    val catTools: String get() = core.catTools
    val catProductivity: String get() = core.catProductivity
    val catEntertainment: String get() = core.catEntertainment
    val catOther: String get() = core.catOther
    val statusWaiting: String get() = core.statusWaiting
    val statusReady: String get() = core.statusReady
    val statusActive: String get() = core.statusActive
    val statusCompleted: String get() = core.statusCompleted
    val statusCancelled: String get() = core.statusCancelled
    val statusPublished: String get() = core.statusPublished
    val themeSystem: String get() = core.themeSystem
    val themeLight: String get() = core.themeLight
    val themeDark: String get() = core.themeDark
    val trustNewcomer: String get() = core.trustNewcomer
    val trustReliable: String get() = core.trustReliable
    val trustTrusted: String get() = core.trustTrusted
    val trustGuardian: String get() = core.trustGuardian
    val chooseLanguageTitle: String get() = core.chooseLanguageTitle
    val chooseLanguageSubtitle: String get() = core.chooseLanguageSubtitle
    val searchLanguageHint: String get() = core.searchLanguageHint
    val continueBtn: String get() = core.continueBtn
    val applyLanguageBtn: String get() = core.applyLanguageBtn
    val skipBtn: String get() = core.skipBtn
    val getStartedBtn: String get() = core.getStartedBtn
    val onboardingPage1Title: String get() = core.onboardingPage1Title
    val onboardingPage1Desc: String get() = core.onboardingPage1Desc
    val onboardingPage2Title: String get() = core.onboardingPage2Title
    val onboardingPage2Desc: String get() = core.onboardingPage2Desc
    val onboardingPage3Title: String get() = core.onboardingPage3Title
    val onboardingPage3Desc: String get() = core.onboardingPage3Desc
    val welcomeTitle: String get() = core.welcomeTitle
    val authFeature1Title: String get() = core.authFeature1Title
    val authFeature1Desc: String get() = core.authFeature1Desc
    val authFeature2Title: String get() = core.authFeature2Title
    val authFeature2Desc: String get() = core.authFeature2Desc
    val authFeature3Title: String get() = core.authFeature3Title
    val authFeature3Desc: String get() = core.authFeature3Desc
    val signInWithGoogle: String get() = core.signInWithGoogle
    val signingIn: String get() = core.signingIn
    val privacyPolicy: String get() = core.privacyPolicy
    val termsAndConditions: String get() = core.termsAndConditions
    val ageRequirementNote: String get() = core.ageRequirementNote
    val completeProfileTitle: String get() = core.completeProfileTitle
    val signedInAsFormat: String get() = core.signedInAsFormat
    val displayNameLabel: String get() = core.displayNameLabel
    val defaultDeveloperName: String get() = core.defaultDeveloperName
    val bioLabel: String get() = core.bioLabel
    val bioPlaceholder: String get() = core.bioPlaceholder
    val ageConfirmCheckbox: String get() = core.ageConfirmCheckbox
    val privacyConfirmCheckbox: String get() = core.privacyConfirmCheckbox
    val privacyShortLink: String get() = core.privacyShortLink
    val termsShortLink: String get() = core.termsShortLink
    val createProfileBtn: String get() = core.createProfileBtn
    val useDifferentAccountBtn: String get() = core.useDifferentAccountBtn
    val failedSaveProfile: String get() = core.failedSaveProfile
    val firebaseSetupTitle: String get() = core.firebaseSetupTitle
    val firebaseSetupSubtitle: String get() = core.firebaseSetupSubtitle
    val missingConfigTitle: String get() = core.missingConfigTitle
    val firebaseSetupStepsText: String get() = core.firebaseSetupStepsText
    val recheckFirebaseBtn: String get() = core.recheckFirebaseBtn
    val wizardStepCounterFormat: String get() = core.wizardStepCounterFormat
    val wizardIntroTitle: String get() = core.wizardIntroTitle
    val wizardIntroSubtitle: String get() = core.wizardIntroSubtitle
    val wizardIntroBenefit1: String get() = core.wizardIntroBenefit1
    val wizardIntroBenefit2: String get() = core.wizardIntroBenefit2
    val wizardIntroBenefit3: String get() = core.wizardIntroBenefit3
    val wizardIntroRequiredTitle: String get() = core.wizardIntroRequiredTitle
    val wizardIntroRequiredBody: String get() = core.wizardIntroRequiredBody
    val wizardIntroCta: String get() = core.wizardIntroCta
    val wizardStep1Title: String get() = core.wizardStep1Title
    val wizardStep1WhyTitle: String get() = core.wizardStep1WhyTitle
    val wizardStep1WhyBody: String get() = core.wizardStep1WhyBody
    val wizardStep1HowTitle: String get() = core.wizardStep1HowTitle
    val wizardStep1HowStep1: String get() = core.wizardStep1HowStep1
    val wizardStep1HowStep2: String get() = core.wizardStep1HowStep2
    val wizardStep1HowStep3: String get() = core.wizardStep1HowStep3
    val wizardStep1DiagramHeader: String get() = core.wizardStep1DiagramHeader
    val wizardStep1DiagramCaption: String get() = core.wizardStep1DiagramCaption
    val wizardStep1SignedInTitle: String get() = core.wizardStep1SignedInTitle
    val wizardStep1SignedInHint: String get() = core.wizardStep1SignedInHint
    val wizardStep1FallbackAccount: String get() = core.wizardStep1FallbackAccount
    val wizardStep1Cta: String get() = core.wizardStep1Cta
    val wizardStep2Title: String get() = core.wizardStep2Title
    val wizardStep2Subtitle: String get() = core.wizardStep2Subtitle
    val wizardTutorialBadge: String get() = core.wizardTutorialBadge
    val wizardTutorialTitle: String get() = core.wizardTutorialTitle
    val wizardTutorialSubtitle: String get() = core.wizardTutorialSubtitle
    val wizardWatchTutorialBtn: String get() = core.wizardWatchTutorialBtn
    val wizardWatchedCheckbox: String get() = core.wizardWatchedCheckbox
    val wizardGroupCardTitle: String get() = core.wizardGroupCardTitle
    val wizardGroupCardSubtitle: String get() = core.wizardGroupCardSubtitle
    val wizardOpenJoinGroupBtn: String get() = core.wizardOpenJoinGroupBtn
    val wizardJoinedGroupCheckbox: String get() = core.wizardJoinedGroupCheckbox
    val wizardStep2Cta: String get() = core.wizardStep2Cta
    val wizardStep2UnlockHint: String get() = core.wizardStep2UnlockHint
    val wizardStep3Title: String get() = core.wizardStep3Title
    val wizardStep3Subtitle: String get() = core.wizardStep3Subtitle
    val wizardGroupEmailLabel: String get() = core.wizardGroupEmailLabel
    val wizardHowToAddTitle: String get() = core.wizardHowToAddTitle
    val wizardZoomHint: String get() = core.wizardZoomHint
    val wizardStepNumberFormat: String get() = core.wizardStepNumberFormat
    val wizardGuideSteps: List<GuideStepCopy> get() = core.wizardGuideSteps
    val wizardStep3Cta: String get() = core.wizardStep3Cta
    val wizardFinalStepBadge: String get() = core.wizardFinalStepBadge
    val wizardStep4Title: String get() = core.wizardStep4Title
    val wizardWrongEmailTitle: String get() = core.wizardWrongEmailTitle
    val wizardWrongEmailPreviewTitle: String get() = core.wizardWrongEmailPreviewTitle
    val wizardWrongEmailSubtitle: String get() = core.wizardWrongEmailSubtitle
    val wizardFixAccordionTitle: String get() = core.wizardFixAccordionTitle
    val wizardFixStep1: String get() = core.wizardFixStep1
    val wizardFixStep2: String get() = core.wizardFixStep2
    val wizardFixStep3: String get() = core.wizardFixStep3
    val wizardSameEmailCheckbox: String get() = core.wizardSameEmailCheckbox
    val wizardReadyBanner: String get() = core.wizardReadyBanner
    val wizardStartTestingCta: String get() = core.wizardStartTestingCta
    val wizardCompleteError: String get() = core.wizardCompleteError
    val quickAppsTitle: String get() = core.quickAppsTitle
    val quickAppsSubtitle: String get() = core.quickAppsSubtitle
    val notificationsDesc: String get() = core.notificationsDesc
    val todayCounterFormat: String get() = core.todayCounterFormat
    val earlyBirdBannerFormat: String get() = core.earlyBirdBannerFormat
    val searchAppsHint: String get() = core.searchAppsHint
    val loadingQuickApps: String get() = core.loadingQuickApps
    val noListedAppsTitle: String get() = core.noListedAppsTitle
    val noListedAppsSubtitle: String get() = core.noListedAppsSubtitle
    val addAppToLibrary: String get() = core.addAppToLibrary
    val yourAppBadge: String get() = core.yourAppBadge
    val alreadyTestedBadge: String get() = core.alreadyTestedBadge
    val testedSummaryFormat: String get() = core.testedSummaryFormat
    val testedShortFormat: String get() = apps.testedShortFormat
    val activeFor7Days: String get() = apps.activeFor7Days
    val listingExpired: String get() = apps.listingExpired
    val expiresInDaysFormat: String get() = apps.expiresInDaysFormat
    val expiresInHoursFormat: String get() = apps.expiresInHoursFormat
    val noDescriptionProvided: String get() = apps.noDescriptionProvided
    val testerProgressLabel: String get() = apps.testerProgressLabel
    val listingWindowLabel: String get() = apps.listingWindowLabel
    val testCredentialsTitle: String get() = apps.testCredentialsTitle
    val emailUsernameLabel: String get() = apps.emailUsernameLabel
    val passwordLabel: String get() = apps.passwordLabel
    val testEmailCopied: String get() = apps.testEmailCopied
    val testPasswordCopied: String get() = apps.testPasswordCopied
    val openPlayStore: String get() = apps.openPlayStore
    val viewFullAppDetails: String get() = apps.viewFullAppDetails
    val sparksEarnedTitle: String get() = apps.sparksEarnedTitle
    val sparksEarnedBodyFormat: String get() = apps.sparksEarnedBodyFormat
    val sparksEarnedKeepNote: String get() = apps.sparksEarnedKeepNote
    val awesomeBtn: String get() = apps.awesomeBtn
    val quickAppsDiscoveryTitle: String get() = apps.quickAppsDiscoveryTitle
    val searchByAppOrDev: String get() = apps.searchByAppOrDev
    val loadingValidApps: String get() = apps.loadingValidApps
    val noAppsFoundTitle: String get() = apps.noAppsFoundTitle
    val noAppsFoundSubtitle: String get() = apps.noAppsFoundSubtitle
    val submitAppBtn: String get() = apps.submitAppBtn
    val volunteersOpenFormat: String get() = apps.volunteersOpenFormat
    val viewDetailsBtn: String get() = apps.viewDetailsBtn
    val appDetailsTitle: String get() = apps.appDetailsTitle
    val loadingAppDetails: String get() = apps.loadingAppDetails
    val appNotFoundTitle: String get() = apps.appNotFoundTitle
    val appNotFoundSubtitle: String get() = apps.appNotFoundSubtitle
    val nothingToShowYet: String get() = apps.nothingToShowYet
    val setupDaySubtitle: String get() = apps.setupDaySubtitle
    val aboutThisApp: String get() = apps.aboutThisApp
    val testingNotesFormat: String get() = apps.testingNotesFormat
    val installedByUserFormat: String get() = apps.installedByUserFormat
    val memberAppFallbackFormat: String get() = apps.memberAppFallbackFormat
    val developerBtn: String get() = apps.developerBtn
    val reportBtn: String get() = apps.reportBtn
    val volunteerFeedbackTitle: String get() = apps.volunteerFeedbackTitle
    val loadingFeedback: String get() = apps.loadingFeedback
    val noFeedbackYetTitle: String get() = apps.noFeedbackYetTitle
    val noFeedbackYetSubtitle: String get() = apps.noFeedbackYetSubtitle
    val dayNumberFormat: String get() = apps.dayNumberFormat
    val functionalityFormat: String get() = apps.functionalityFormat
    val usabilityFormat: String get() = apps.usabilityFormat
    val bugsFormat: String get() = apps.bugsFormat
    val suggestionsFormat: String get() = apps.suggestionsFormat
    val playStoreShort: String get() = apps.playStoreShort
    val blueTickBtn: String get() = apps.blueTickBtn
    val verifyGroupInstallBtn: String get() = apps.verifyGroupInstallBtn
    val installForBlueTickWarningFormat: String get() = apps.installForBlueTickWarningFormat
    val blueTickVerifiedBannerFormat: String get() = apps.blueTickVerifiedBannerFormat
    val unableVerifyInstall: String get() = apps.unableVerifyInstall
    val verifiedRewardBadge: String get() = apps.verifiedRewardBadge
    val openInPlayStore: String get() = apps.openInPlayStore
    val threeStepHeader: String get() = apps.threeStepHeader
    val step1InstallTitle: String get() = apps.step1InstallTitle
    val verifyInstallBtn: String get() = apps.verifyInstallBtn
    val appInstalledBadge: String get() = apps.appInstalledBadge
    val step2Use30sTitle: String get() = apps.step2Use30sTitle
    val openAppBtn: String get() = apps.openAppBtn
    val activeSecondsLeftFormat: String get() = apps.activeSecondsLeftFormat
    val used30sBadge: String get() = apps.used30sBadge
    val step3ReviewTitle: String get() = apps.step3ReviewTitle
    val leaveHonestReviewBtn: String get() = apps.leaveHonestReviewBtn
    val claim20SparksBtn: String get() = apps.claim20SparksBtn
    val myAppsTitle: String get() = apps.myAppsTitle
    val singleAppWord: String get() = apps.singleAppWord
    val pluralAppsWord: String get() = apps.pluralAppsWord
    val addAppBtn: String get() = apps.addAppBtn
    val loadingYourApps: String get() = apps.loadingYourApps
    val noAppsAddedTitle: String get() = apps.noAppsAddedTitle
    val noAppsAddedSubtitle: String get() = apps.noAppsAddedSubtitle
    val addYourAppBtn: String get() = apps.addYourAppBtn
    val listedBadge: String get() = apps.listedBadge
    val notListedBadge: String get() = apps.notListedBadge
    val testersPlanFormat: String get() = apps.testersPlanFormat
    val listAppBtn: String get() = apps.listAppBtn
    val detailsBtn: String get() = apps.detailsBtn
    val manageBtn: String get() = apps.manageBtn
    val notInQueue: String get() = apps.notInQueue
    val queueStatusLabel: String get() = apps.queueStatusLabel
    val testersLabel: String get() = apps.testersLabel
    val planLabel: String get() = apps.planLabel
    val listingStatusLabel: String get() = apps.listingStatusLabel
    val listedInQuickApps: String get() = apps.listedInQuickApps
    val listInQuickApps: String get() = apps.listInQuickApps
    val openLinkBtn: String get() = apps.openLinkBtn
    val editAppBtn: String get() = apps.editAppBtn
    val viewFullDetailsBtn: String get() = apps.viewFullDetailsBtn
    val deleteAppBtn: String get() = apps.deleteAppBtn
    val listOnHomeTitle: String get() = apps.listOnHomeTitle
    val publishForTestersFormat: String get() = apps.publishForTestersFormat
    val twelveTesterListing: String get() = apps.twelveTesterListing
    val adminFreeBadge: String get() = apps.adminFreeBadge
    val coinsCostBadgeFormat: String get() = apps.coinsCostBadgeFormat
    val planFeature1: String get() = apps.planFeature1
    val planFeature2: String get() = apps.planFeature2
    val planFeature3: String get() = apps.planFeature3
    val planFeature4: String get() = apps.planFeature4
    val needCoinsHintFormat: String get() = apps.needCoinsHintFormat
    val listOnHomeAdminBtn: String get() = apps.listOnHomeAdminBtn
    val listOnHomeCostBtnFormat: String get() = apps.listOnHomeCostBtnFormat
    val comingSoonBadge: String get() = apps.comingSoonBadge
    val basicPlanTitle: String get() = apps.basicPlanTitle
    val basicPlanFeatures: List<String> get() = apps.basicPlanFeatures
    val premiumPlanTitle: String get() = apps.premiumPlanTitle
    val premiumPlanFeatures: List<String> get() = apps.premiumPlanFeatures
    val deleteAppTitleFormat: String get() = apps.deleteAppTitleFormat
    val deleteAppBody: String get() = apps.deleteAppBody
    val editAppTitle: String get() = apps.editAppTitle
    val addAppLibraryTitle: String get() = apps.addAppLibraryTitle
    val iconLabel: String get() = apps.iconLabel
    val appNameLabel: String get() = apps.appNameLabel
    val appNameHint: String get() = apps.appNameHint
    val developerNameLabel: String get() = apps.developerNameLabel
    val developerNameHint: String get() = apps.developerNameHint
    val playStoreUrlLabel: String get() = apps.playStoreUrlLabel
    val playStoreUrlHint: String get() = apps.playStoreUrlHint
    val playStoreUrlError: String get() = apps.playStoreUrlError
    val playStoreUrlValidFormat: String get() = apps.playStoreUrlValidFormat
    val playStoreUrlHelper: String get() = apps.playStoreUrlHelper
    val descriptionLabel: String get() = apps.descriptionLabel
    val descriptionPlaceholder: String get() = apps.descriptionPlaceholder
    val requiresLoginTitle: String get() = apps.requiresLoginTitle
    val requiresLoginSubtitle: String get() = apps.requiresLoginSubtitle
    val testEmailLabel: String get() = apps.testEmailLabel
    val testPasswordLabel: String get() = apps.testPasswordLabel
    val testPasswordHint: String get() = apps.testPasswordHint
    val watchTutorialBannerTitle: String get() = apps.watchTutorialBannerTitle
    val watchTutorialBannerSubtitle: String get() = apps.watchTutorialBannerSubtitle
    val playConsoleSetupCheckbox: String get() = apps.playConsoleSetupCheckbox
    val saveChangesBtn: String get() = apps.saveChangesBtn
    val addAppSubmitBtn: String get() = apps.addAppSubmitBtn
    val formErrAppName: String get() = apps.formErrAppName
    val formErrDevName: String get() = apps.formErrDevName
    val formErrPlayUrl: String get() = apps.formErrPlayUrl
    val formErrLoginCreds: String get() = apps.formErrLoginCreds
    val formErrRequired: String get() = apps.formErrRequired
    val groupsTitle: String get() = apps.groupsTitle
    val groupsSubtitle: String get() = apps.groupsSubtitle
    val joinGroupTab: String get() = apps.joinGroupTab
    val myGroupsTab: String get() = apps.myGroupsTab
    val loadingQueue: String get() = apps.loadingQueue
    val yourGroupAwaits: String get() = apps.yourGroupAwaits
    val firstToJoinFormat: String get() = apps.firstToJoinFormat
    val joinedSpotsFormat: String get() = apps.joinedSpotsFormat
    val nextGroupForming: String get() = apps.nextGroupForming
    val autoPlacedNote: String get() = apps.autoPlacedNote
    val yourBalanceFormat: String get() = apps.yourBalanceFormat
    val viewFormingGroupFormat: String get() = apps.viewFormingGroupFormat
    val joinGroupAdminFree: String get() = apps.joinGroupAdminFree
    val joinGroupCostFormat: String get() = apps.joinGroupCostFormat
    val howGroupsWorkTitle: String get() = apps.howGroupsWorkTitle
    val groupStep1: String get() = groups.groupStep1
    val groupStep2: String get() = groups.groupStep2
    val groupStep3: String get() = groups.groupStep3
    val groupStep4: String get() = groups.groupStep4
    val groupRulesTitle: String get() = groups.groupRulesTitle
    val joinCostLabel: String get() = groups.joinCostLabel
    val groupCompleteLabel: String get() = groups.groupCompleteLabel
    val dayMissedLabel: String get() = groups.dayMissedLabel
    val leftEarlyLabel: String get() = groups.leftEarlyLabel
    val loadingYourGroups: String get() = groups.loadingYourGroups
    val noActiveGroupsTitle: String get() = groups.noActiveGroupsTitle
    val noActiveGroupsSubtitle: String get() = groups.noActiveGroupsSubtitle
    val joinAGroupBtn: String get() = groups.joinAGroupBtn
    val selectYourAppTitle: String get() = groups.selectYourAppTitle
    val addAppBeforeGroupMsg: String get() = groups.addAppBeforeGroupMsg
    val groupPickerAdminDesc: String get() = groups.groupPickerAdminDesc
    val groupPickerCostDesc: String get() = groups.groupPickerCostDesc
    val joinAdminFreeShort: String get() = groups.joinAdminFreeShort
    val joinCostShort: String get() = groups.joinCostShort
    val packIdFormat: String get() = groups.packIdFormat
    val cycle14DayFormat: String get() = groups.cycle14DayFormat
    val volunteerTestersFormat: String get() = groups.volunteerTestersFormat
    val startsAtDevsFormat: String get() = groups.startsAtDevsFormat
    val youAreMember: String get() = groups.youAreMember
    val openForVolunteers: String get() = groups.openForVolunteers
    val openPackBtn: String get() = groups.openPackBtn
    val viewJoinBtn: String get() = groups.viewJoinBtn
    val devsCountFormat: String get() = groups.devsCountFormat
    val daysCountFormat: String get() = groups.daysCountFormat
    val groupCompletedFormat: String get() = groups.groupCompletedFormat
    val groupCancelledStatus: String get() = groups.groupCancelledStatus
    val groupSetupPhaseStatus: String get() = groups.groupSetupPhaseStatus
    val groupActiveStatus: String get() = groups.groupActiveStatus
    val groupFormingStatus: String get() = groups.groupFormingStatus
    val viewGroupBtn: String get() = groups.viewGroupBtn
    val groupDetailsTitle: String get() = groups.groupDetailsTitle
    val loadingGroupDetails: String get() = groups.loadingGroupDetails
    val groupNotFoundTitle: String get() = groups.groupNotFoundTitle
    val groupNotFoundSubtitle: String get() = groups.groupNotFoundSubtitle
    val mutualGroupSubtitleFormat: String get() = groups.mutualGroupSubtitleFormat
    val devsLabel: String get() = groups.devsLabel
    val durationLabel: String get() = groups.durationLabel
    val toJoinLabel: String get() = groups.toJoinLabel
    val openBtn: String get() = groups.openBtn
    val groupChatBtn: String get() = groups.groupChatBtn
    val joinGroupSpotsLeftFormat: String get() = groups.joinGroupSpotsLeftFormat
    val dailyCheckinCompletedFormat: String get() = groups.dailyCheckinCompletedFormat
    val dailyCheckinDayFormat: String get() = groups.dailyCheckinDayFormat
    val cancelGroupBtn: String get() = groups.cancelGroupBtn
    val setupDayStartsIn: String get() = groups.setupDayStartsIn
    val todayEndsIn: String get() = groups.todayEndsIn
    val dayOfTotalFormat: String get() = groups.dayOfTotalFormat
    val todaysWorkTitle: String get() = groups.todaysWorkTitle
    val todaysWorkSubtitle: String get() = groups.todaysWorkSubtitle
    val installedCountBadgeFormat: String get() = groups.installedCountBadgeFormat
    val yourAppInGroupTitle: String get() = groups.yourAppInGroupTitle
    val devsOpenedTodayFormat: String get() = groups.devsOpenedTodayFormat
    val testedByUserFormat: String get() = groups.testedByUserFormat
    val daysDoneLabel: String get() = groups.daysDoneLabel
    val missedLabel: String get() = groups.missedLabel
    val blueTicksLabel: String get() = groups.blueTicksLabel
    val groupMembersHeaderFormat: String get() = groups.groupMembersHeaderFormat
    val waitingForMembersTitle: String get() = groups.waitingForMembersTitle
    val waitingForMembersSubtitle: String get() = groups.waitingForMembersSubtitle
    val removedBadge: String get() = groups.removedBadge
    val activeTickBadge: String get() = groups.activeTickBadge
    val peerBlueTicksFormat: String get() = groups.peerBlueTicksFormat
    val leavingPenaltiesTitle: String get() = groups.leavingPenaltiesTitle
    val leavingPenaltiesBodyFormat: String get() = groups.leavingPenaltiesBodyFormat
    val leaveGroupBtn: String get() = groups.leaveGroupBtn
    val testingTimelineTitleFormat: String get() = groups.testingTimelineTitleFormat
    val fourteenDayRuleHint: String get() = groups.fourteenDayRuleHint
    val checkedInStatus: String get() = groups.checkedInStatus
    val todayCheckinStatus: String get() = groups.todayCheckinStatus
    val missedPenaltyStatus: String get() = groups.missedPenaltyStatus
    val upcomingStatus: String get() = groups.upcomingStatus
    val dayDateFormat: String get() = groups.dayDateFormat
    val feedbackLoggedBadge: String get() = groups.feedbackLoggedBadge
    val complianceNoticeFormat: String get() = groups.complianceNoticeFormat
    val dailyCheckinAppsTitle: String get() = groups.dailyCheckinAppsTitle
    val testedRewardProgressFormat: String get() = groups.testedRewardProgressFormat
    val installedVerifiedMsg: String get() = groups.installedVerifiedMsg
    val tapTestVerifyMsg: String get() = groups.tapTestVerifyMsg
    val testBtn: String get() = groups.testBtn
    val logDayFeedbackFormat: String get() = groups.logDayFeedbackFormat
    val leaveActiveGroupTitle: String get() = groups.leaveActiveGroupTitle
    val leaveActiveGroupBodyFormat: String get() = groups.leaveActiveGroupBodyFormat
    val leavingBtn: String get() = groups.leavingBtn
    val volunteerAgreementTitle: String get() = groups.volunteerAgreementTitle
    val volunteerAgreementBodyFormat: String get() = groups.volunteerAgreementBodyFormat
    val acceptAgreementCheckbox: String get() = groups.acceptAgreementCheckbox
    val joiningBtn: String get() = groups.joiningBtn
    val joinGroupPlain: String get() = groups.joinGroupPlain
    val dailyCheckinTopBarFormat: String get() = groups.dailyCheckinTopBarFormat
    val preparingCheckin: String get() = groups.preparingCheckin
    val packNotFound: String get() = groups.packNotFound
    val dayCheckinRecordedFormat: String get() = groups.dayCheckinRecordedFormat
    val dayAlreadyCompletedFormat: String get() = groups.dayAlreadyCompletedFormat
    val checkinEarnedCoinsFormat: String get() = groups.checkinEarnedCoinsFormat
    val checkinCompletedThanksFormat: String get() = groups.checkinCompletedThanksFormat
    val checkinDuplicateNote: String get() = groups.checkinDuplicateNote
    val backToTimelineBtn: String get() = groups.backToTimelineBtn
    val appDayFormat: String get() = groups.appDayFormat
    val todaysInstructionsLabel: String get() = groups.todaysInstructionsLabel
    val honestFeedbackNotice: String get() = groups.honestFeedbackNotice
    val functionalityInputLabel: String get() = groups.functionalityInputLabel
    val functionalityInputHint: String get() = groups.functionalityInputHint
    val usabilityInputLabel: String get() = groups.usabilityInputLabel
    val usabilityInputHint: String get() = groups.usabilityInputHint
    val bugsInputLabel: String get() = groups.bugsInputLabel
    val bugsInputHint: String get() = groups.bugsInputHint
    val suggestionsInputLabel: String get() = groups.suggestionsInputLabel
    val suggestionsInputHint: String get() = groups.suggestionsInputHint
    val voluntaryCheckinCheckbox: String get() = groups.voluntaryCheckinCheckbox
    val submitDayCheckinFormat: String get() = groups.submitDayCheckinFormat
    val testingReportTitle: String get() = groups.testingReportTitle
    val activePacksLabel: String get() = groups.activePacksLabel
    val checkInsLabel: String get() = groups.checkInsLabel
    val feedbackSentLabel: String get() = groups.feedbackSentLabel
    val missedDaysLabel: String get() = groups.missedDaysLabel
    val overallConsistencyLabel: String get() = groups.overallConsistencyLabel
    val cycleActivityGridTitle: String get() = groups.cycleActivityGridTitle
    val cycleActivityGridSubtitle: String get() = groups.cycleActivityGridSubtitle
    val checkinDistributionTitle: String get() = groups.checkinDistributionTitle
    val dailyCheckinHistoryTitle: String get() = groups.dailyCheckinHistoryTitle
    val noCheckinsTitle: String get() = groups.noCheckinsTitle
    val noCheckinsSubtitle: String get() = groups.noCheckinsSubtitle
    val dayShortPrefix: String get() = groups.dayShortPrefix
    val profileTitle: String get() = groups.profileTitle
    val coinsLabel: String get() = groups.coinsLabel
    val trustLabel: String get() = groups.trustLabel
    val joinedLabel: String get() = groups.joinedLabel
    val completedShortLabel: String get() = groups.completedShortLabel
    val googleGroupSetupTitle: String get() = groups.googleGroupSetupTitle
    val googleGroupSetupSubtitleFormat: String get() = groups.googleGroupSetupSubtitleFormat
    val openGoogleGroupBtn: String get() = groups.openGoogleGroupBtn
    val editProfileLabel: String get() = groups.editProfileLabel
    val changeLanguageLabel: String get() = groups.changeLanguageLabel
    val sparksHistoryLabel: String get() = groups.sparksHistoryLabel
    val trustScoreDetailsLabel: String get() = groups.trustScoreDetailsLabel
    val testingReportLabel: String get() = groups.testingReportLabel
    val notificationsLabel: String get() = groups.notificationsLabel
    val settingsLabel: String get() = groups.settingsLabel
    val privacyPolicyLabel: String get() = groups.privacyPolicyLabel
    val termsConditionsLabel: String get() = groups.termsConditionsLabel
    val communityGuidelinesLabel: String get() = social.communityGuidelinesLabel
    val faqLabel: String get() = social.faqLabel
    val contactSupportLabel: String get() = social.contactSupportLabel
    val reportIssueLabel: String get() = social.reportIssueLabel
    val logoutLabel: String get() = social.logoutLabel
    val deleteAccountDataLabel: String get() = social.deleteAccountDataLabel
    val deleteAccountDialogTitle: String get() = social.deleteAccountDialogTitle
    val deleteAccountDialogBody: String get() = social.deleteAccountDialogBody
    val deletePermanentlyBtn: String get() = social.deletePermanentlyBtn
    val deletingBtn: String get() = social.deletingBtn
    val editProfileTitle: String get() = social.editProfileTitle
    val userIdPrefixFormat: String get() = social.userIdPrefixFormat
    val displayNameReqLabel: String get() = social.displayNameReqLabel
    val devBioLabel: String get() = social.devBioLabel
    val avatarUrlLabel: String get() = social.avatarUrlLabel
    val saveProfileChangesBtn: String get() = social.saveProfileChangesBtn
    val appearanceTitle: String get() = social.appearanceTitle
    val allLanguagesBtn: String get() = social.allLanguagesBtn
    val notificationPrefsTitle: String get() = social.notificationPrefsTitle
    val notifyMaster: String get() = social.notifyMaster
    val notifyNewPacks: String get() = social.notifyNewPacks
    val notifyMembership: String get() = social.notifyMembership
    val notifyStarting: String get() = social.notifyStarting
    val notifyDaily: String get() = social.notifyDaily
    val notifyFeedback: String get() = social.notifyFeedback
    val notifyCompleted: String get() = social.notifyCompleted
    val notifySecurity: String get() = social.notifySecurity
    val privacySafetyTitle: String get() = social.privacySafetyTitle
    val hideBioSwitch: String get() = social.hideBioSwitch
    val blockedUsersTitle: String get() = social.blockedUsersTitle
    val deleteDataBtn: String get() = social.deleteDataBtn
    val deleteDataDialogTitle: String get() = social.deleteDataDialogTitle
    val deleteDataDialogBody: String get() = social.deleteDataDialogBody
    val confirmDeleteBtn: String get() = social.confirmDeleteBtn
    val sparksBalanceHistoryTitle: String get() = social.sparksBalanceHistoryTitle
    val availableSparksLabel: String get() = social.availableSparksLabel
    val adminActiveSummaryFormat: String get() = social.adminActiveSummaryFormat
    val userSparksSummaryFormat: String get() = social.userSparksSummaryFormat
    val aboutSparksTitle: String get() = social.aboutSparksTitle
    val aboutSparksBody: String get() = social.aboutSparksBody
    val earnedSparksLedgerTitle: String get() = social.earnedSparksLedgerTitle
    val loadingSparksLedger: String get() = social.loadingSparksLedger
    val noSparksTxTitle: String get() = social.noSparksTxTitle
    val noSparksTxSubtitle: String get() = social.noSparksTxSubtitle
    val trustScoreScreenTitle: String get() = social.trustScoreScreenTitle
    val currentTrustScoreLabel: String get() = social.currentTrustScoreLabel
    val packsStatsFormat: String get() = social.packsStatsFormat
    val scoringRulesTitle: String get() = social.scoringRulesTitle
    val scoringRulesList: List<String> get() = social.scoringRulesList
    val trustHistoryTitle: String get() = social.trustHistoryTitle
    val loadingTrustHistory: String get() = social.loadingTrustHistory
    val noTrustEventsTitle: String get() = social.noTrustEventsTitle
    val noTrustEventsSubtitle: String get() = social.noTrustEventsSubtitle
    val scorePrefixFormat: String get() = social.scorePrefixFormat
    val markAllReadBtn: String get() = social.markAllReadBtn
    val notifFilterAll: String get() = social.notifFilterAll
    val notifFilterSparks: String get() = social.notifFilterSparks
    val notifFilterGroups: String get() = social.notifFilterGroups
    val enablePushPrompt: String get() = social.enablePushPrompt
    val allowBtn: String get() = social.allowBtn
    val loadingNotifications: String get() = social.loadingNotifications
    val allCaughtUpTitle: String get() = social.allCaughtUpTitle
    val allCaughtUpAllSubtitle: String get() = social.allCaughtUpAllSubtitle
    val allCaughtUpFilterFormat: String get() = social.allCaughtUpFilterFormat
    val packGroupChatTitle: String get() = social.packGroupChatTitle
    val chatMutedNotice: String get() = social.chatMutedNotice
    val chatRulesNotice: String get() = social.chatRulesNotice
    val loadingMessages: String get() = social.loadingMessages
    val startConversationTitle: String get() = social.startConversationTitle
    val startConversationSubtitle: String get() = social.startConversationSubtitle
    val systemAlertLabel: String get() = social.systemAlertLabel
    val youLabel: String get() = social.youLabel
    val reportMessageBtn: String get() = social.reportMessageBtn
    val blockUserFormat: String get() = social.blockUserFormat
    val shareNotesHint: String get() = social.shareNotesHint
    val packMembersCountFormat: String get() = social.packMembersCountFormat
    val memberCheckinsFormat: String get() = social.memberCheckinsFormat
    val installedCountShortFormat: String get() = social.installedCountShortFormat
    val communityMemberTitle: String get() = social.communityMemberTitle
    val loadingMemberProfile: String get() = social.loadingMemberProfile
    val profileUnavailableTitle: String get() = social.profileUnavailableTitle
    val profileUnavailableSubtitle: String get() = social.profileUnavailableSubtitle
    val packsJoinedLabel: String get() = social.packsJoinedLabel
    val reportUserBtn: String get() = social.reportUserBtn
    val blockUserBtn: String get() = social.blockUserBtn
    val userBlockedFormat: String get() = social.userBlockedFormat
    val faqTitle: String get() = social.faqTitle
    val faqItems: List<FaqCopy> get() = social.faqItems
    val guidelinesSections: List<SectionCopy> get() = social.guidelinesSections
    val privacySections: List<SectionCopy> get() = social.privacySections
    val termsSections: List<SectionCopy> get() = social.termsSections
    val contactSupportTitle: String get() = social.contactSupportTitle
    val humanSupportTitle: String get() = social.humanSupportTitle
    val humanSupportBody: String get() = social.humanSupportBody
    val supportEmailLine: String get() = social.supportEmailLine
    val emailSupportTeamBtn: String get() = social.emailSupportTeamBtn
    val submitSafetyReportBtn: String get() = social.submitSafetyReportBtn
    val reportIssueTitle: String get() = social.reportIssueTitle
    val reportInfoBanner: String get() = social.reportInfoBanner
    val reportSuccessBanner: String get() = social.reportSuccessBanner
    val whatReportingLabel: String get() = social.whatReportingLabel
    val reasonLabel: String get() = social.reasonLabel
    val referenceIdLabel: String get() = social.referenceIdLabel
    val detailsReviewLabel: String get() = social.detailsReviewLabel
    val detailsReviewHint: String get() = social.detailsReviewHint
    val submitReportReviewBtn: String get() = social.submitReportReviewBtn
    val yourSubmittedReportsTitle: String get() = social.yourSubmittedReportsTitle
    val loadingReports: String get() = social.loadingReports
    val noSubmittedReports: String get() = social.noSubmittedReports
    val queuedReviewBadge: String get() = social.queuedReviewBadge
    val blockedUsersEmptyTitle: String get() = social.blockedUsersEmptyTitle
    val blockedUsersEmptySubtitle: String get() = social.blockedUsersEmptySubtitle
    val loadingBlockedUsers: String get() = social.loadingBlockedUsers
    val blockedDateFormat: String get() = social.blockedDateFormat
    val unblockBtn: String get() = social.unblockBtn
    val reportTargetApp: String get() = social.reportTargetApp
    val reportTargetBrokenUrl: String get() = social.reportTargetBrokenUrl
    val reportTargetChat: String get() = social.reportTargetChat
    val reportTargetUser: String get() = social.reportTargetUser
    val reportTargetOther: String get() = social.reportTargetOther
    val reportReasonBroken: String get() = social.reportReasonBroken
    val reportReasonSpam: String get() = social.reportReasonSpam
    val reportReasonFake: String get() = social.reportReasonFake
    val reportReasonHarassment: String get() = social.reportReasonHarassment
    val reportReasonPrivacy: String get() = social.reportReasonPrivacy
    val notifTypeMap: Map<NotificationType, String> get() = social.notifTypeMap
    fun wizardStepCounter(step: Int): String = String.format(Locale.US, wizardStepCounterFormat, step)
    fun byDeveloper(name: String): String = String.format(Locale.getDefault(), byDeveloperFormat, name)
    fun todayCounter(count: Int): String = String.format(Locale.getDefault(), todayCounterFormat, count)
    fun earlyBirdOffer(claimed: Int): String = String.format(Locale.getDefault(), earlyBirdBannerFormat, claimed)
    fun coinsDisplay(coins: Int, email: String?): String =
        if (com.example.util.AppVerificationHelper.isAdminEmail(email)) "$unlimitedLabel ⚡" else "$coins ⚡"

    fun formatExpiryCountdown(expiresAt: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
        val targetMillis = expiresAt?.toDate()?.time ?: return activeFor7Days
        val remaining = targetMillis - nowMillis
        if (remaining <= 0L) return listingExpired
        val days = TimeUnit.MILLISECONDS.toDays(remaining)
        return if (days >= 1L) {
            String.format(Locale.getDefault(), expiresInDaysFormat, days)
        } else {
            val hours = TimeUnit.MILLISECONDS.toHours(remaining).coerceAtLeast(1L)
            String.format(Locale.getDefault(), expiresInHoursFormat, hours)
        }
    }

    fun appCategoryLabel(raw: String): String = when (AppCategory.fromString(raw)) {
        AppCategory.GAMES -> catGames
        AppCategory.EDUCATION -> catEducation
        AppCategory.TOOLS -> catTools
        AppCategory.PRODUCTIVITY -> catProductivity
        AppCategory.ENTERTAINMENT -> catEntertainment
    }

    fun packStatusLabel(status: PackStatus): String = when (status) {
        PackStatus.WAITING_FOR_MEMBERS -> statusWaiting
        PackStatus.READY_TO_START -> statusReady
        PackStatus.ACTIVE -> statusActive
        PackStatus.COMPLETED -> statusCompleted
        PackStatus.CANCELLED -> statusCancelled
    }

    fun themeModeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> themeSystem
        ThemeMode.LIGHT -> themeLight
        ThemeMode.DARK -> themeDark
    }

    fun trustLevelLabel(level: TrustLevel): String = when (level) {
        TrustLevel.NEWCOMER -> trustNewcomer
        TrustLevel.RELIABLE -> trustReliable
        TrustLevel.TRUSTED -> trustTrusted
        TrustLevel.GUARDIAN -> trustGuardian
    }

    fun reportTargetLabel(type: ReportTargetType): String = when (type) {
        ReportTargetType.APP -> reportTargetApp
        ReportTargetType.BROKEN_URL -> reportTargetBrokenUrl
        ReportTargetType.CHAT_MESSAGE -> reportTargetChat
        ReportTargetType.USER -> reportTargetUser
        ReportTargetType.OTHER -> reportTargetOther
    }

    fun reportReasonLabel(reason: ReportReason): String = when (reason) {
        ReportReason.SPAM -> reportReasonSpam
        ReportReason.BROKEN_LINK -> reportReasonBroken
        ReportReason.ABUSE -> reportReasonHarassment
        ReportReason.POLICY_VIOLATION -> reportReasonPrivacy
        ReportReason.MISLEADING_CLAIMS -> reportReasonFake
        ReportReason.OTHER -> catOther
    }

    fun notificationTypeLabel(type: NotificationType): String =
        notifTypeMap[type] ?: type.label

    fun appsCountBadge(count: Int): String = "$count ${if (count == 1) singleAppWord else pluralAppsWord}"
}

val LocalAppStrings = staticCompositionLocalOf { EnglishAppStrings }

fun appStringsForCode(code: String): AppStrings {
    val normalized = code.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
    return when (normalized) {
        "en" -> EnglishAppStrings
        "hi" -> HindiAppStrings
        "ar" -> ArabicAppStrings
        "es" -> SpanishAppStrings
        "fr" -> FrenchAppStrings
        "de" -> GermanAppStrings
        "pt" -> PortugueseAppStrings
        "it" -> ItalianAppStrings
        "ru" -> RussianAppStrings
        "id" -> IndonesianAppStrings
        "tr" -> TurkishAppStrings
        "vi" -> VietnameseAppStrings
        "bn" -> BengaliAppStrings
        "ta" -> TamilAppStrings
        "te" -> TeluguAppStrings
        "mr" -> MarathiAppStrings
        "gu" -> GujaratiAppStrings
        "ur" -> UrduAppStrings
        "ja" -> JapaneseAppStrings
        "ko" -> KoreanAppStrings
        "zh" -> ChineseAppStrings
        else -> globalStringsFallback(normalized)
    }
}
