package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.auth.configureAppCheck
import com.example.auth.signOutUser
import com.example.billing.BillingManager
import com.example.billing.BillingUiState
import com.example.data.AcademicTerm
import com.example.data.Chapter
import com.example.data.ChapterNavContext
import com.example.data.ChapterQna
import com.example.data.ClassLink
import com.example.data.ClassLinkType
import com.example.data.Course
import com.example.data.EduWorldRepository
import com.example.data.Enrollment
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Lesson
import com.example.data.McqQuestion
import com.example.data.SubChapter
import com.example.data.SubSubject
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.AiQnaViewModel
import com.example.ui.EduWorldViewModel
import com.example.ui.components.EduMotion
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChapterDetailScreen
import com.example.ui.screens.ChaptersScreen
import com.example.ui.screens.ClassLinksScreen
import com.example.ui.screens.CourseEnrollScreen
import com.example.ui.screens.CourseSubjectsScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InAppPdfViewerScreen
import com.example.ui.screens.InAppWebViewerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QnaScreen
import com.example.ui.screens.StudyNotesScreen
import com.example.ui.screens.SubSubjectsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.EduWorldTheme
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateAvailableDialog
import com.example.update.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private const val PREFS_NAME = "eduworld_prefs"
private const val KEY_DARK_MODE = "dark_mode"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasSavedTheme = prefs.contains(KEY_DARK_MODE)
        val savedDarkMode = prefs.getBoolean(KEY_DARK_MODE, false)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDarkMode by remember {
                mutableStateOf(if (hasSavedTheme) savedDarkMode else systemDark)
            }

            EduWorldTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EduWorldRoot(
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { enabled ->
                            isDarkMode = enabled
                            prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
                        }
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private sealed class SessionMode {
    data object SignedOut : SessionMode()
    data class GoogleUser(val user: FirebaseUser) : SessionMode()
}

private sealed class AppOverlay {
    data object None : AppOverlay()
    data object Profile : AppOverlay()
    data class CourseEnroll(val course: Course) : AppOverlay()
    data class CourseSubjects(val course: Course) : AppOverlay()
    data class SubSubjects(val course: Course, val subject: Subject) : AppOverlay()
    data class Chapters(val course: Course, val subject: Subject, val subSubject: SubSubject) : AppOverlay()
    data class ChapterDetail(val ctx: ChapterNavContext) : AppOverlay()
    data class StudyNotes(val lesson: Lesson, val returnOverlay: AppOverlay) : AppOverlay()
    data class ClassLinks(val lesson: Lesson, val returnOverlay: AppOverlay) : AppOverlay()
    data class VideoPlayer(val lesson: Lesson, val returnOverlay: AppOverlay) : AppOverlay()
    data class PdfViewer(val title: String, val url: String, val returnOverlay: AppOverlay) : AppOverlay()
    data class WebViewer(val title: String, val url: String, val returnOverlay: AppOverlay) : AppOverlay()
}

private fun AppOverlay.usesFullScreenChrome(): Boolean = when (this) {
    is AppOverlay.StudyNotes,
    is AppOverlay.ClassLinks,
    is AppOverlay.VideoPlayer,
    is AppOverlay.PdfViewer,
    is AppOverlay.WebViewer -> true
    else -> false
}

private data class BottomNavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val studentNavTabs = listOf(
    BottomNavTab(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(R.string.nav_courses, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_courses"),
    BottomNavTab(R.string.nav_qna, Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_qna")
)

private val adminNavTab = BottomNavTab(
    R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"
)

@Composable
private fun EduWorldRoot(
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }

    if (!isFirebaseReady) {
        FirebaseConfigMissingScreen()
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeSession: SessionMode = currentUser?.let { SessionMode.GoogleUser(it) } ?: SessionMode.SignedOut

    when (activeSession) {
        is SessionMode.SignedOut -> AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )

        is SessionMode.GoogleUser -> key(activeSession.user.uid) {
            EduWorldGoogleHost(
                user = activeSession.user,
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode
            )
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "Firebase configuration missing",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Firebase Not Configured",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "This APK was built without app/google-services.json, so sign-in and cloud data are unavailable. Include google-services.json in your build (or via a GitHub Actions secret) and rebuild the APK.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EduWorldGoogleHost(
    user: FirebaseUser,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(context) { EduWorldRepository(context) }
    val billingManager = remember(context) { BillingManager(context) }

    val vm: EduWorldViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer { EduWorldViewModel(user.uid, user, repository) }
        }
    )

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val coursesState by vm.coursesState.collectAsStateWithLifecycle()
    val enrollmentsState by vm.enrollmentsState.collectAsStateWithLifecycle()
    val enrolledCourses by vm.enrolledCourses.collectAsStateWithLifecycle()
    val activeCourse by vm.activeCourse.collectAsStateWithLifecycle()
    val homeSubjectsState by vm.homeSubjectsState.collectAsStateWithLifecycle()
    val selectedSubjectsState by vm.selectedCourseSubjectsState.collectAsStateWithLifecycle()
    val selectedSubSubjectsState by vm.selectedSubSubjectsState.collectAsStateWithLifecycle()
    val selectedChaptersState by vm.selectedChaptersState.collectAsStateWithLifecycle()
    val selectedSubChaptersState by vm.selectedSubChaptersState.collectAsStateWithLifecycle()
    val selectedLessonsState by vm.selectedLessonsState.collectAsStateWithLifecycle()
    val selectedExamsState by vm.selectedExamsState.collectAsStateWithLifecycle()
    val selectedChapterQnaState by vm.selectedChapterQnaState.collectAsStateWithLifecycle()
    val examAttemptsState by vm.examAttemptsState.collectAsStateWithLifecycle()
    val allUsersState by vm.allUsersState.collectAsStateWithLifecycle()
    val allEnrollmentsState by vm.allEnrollmentsState.collectAsStateWithLifecycle()
    val allExamAttemptsState by vm.allExamAttemptsState.collectAsStateWithLifecycle()

    val isBillingReady by billingManager.isReady.collectAsStateWithLifecycle()
    val billingState by billingManager.billingState.collectAsStateWithLifecycle()
    val productsMap by billingManager.productsMap.collectAsStateWithLifecycle()
    var billingCompletedTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(billingManager) {
        billingManager.startConnection()
    }

    DisposableEffect(billingManager) {
        onDispose { billingManager.endConnection() }
    }

    LaunchedEffect(coursesState, isBillingReady) {
        val loadedCourses = (coursesState as? UiState.Success)?.data ?: return@LaunchedEffect
        val productIds = loadedCourses
            .filter { it.isPaid && it.playProductId.isNotBlank() }
            .map { it.playProductId }
        if (productIds.isNotEmpty() && isBillingReady) {
            billingManager.queryProducts(productIds)
        }
    }

    LaunchedEffect(billingState) {
        val success = billingState as? BillingUiState.Success ?: return@LaunchedEffect
        vm.enrollInCourse(
            course = success.course,
            purchaseToken = success.purchaseToken,
            playProductId = success.productId,
            pricePaidLabel = success.priceLabel,
            onEnrolled = {
                billingManager.clearState()
                billingCompletedTick++
            }
        )
    }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }
        ?: user.displayName ?: user.email?.substringBefore("@") ?: "Learner"

    EduWorldShellContent(
        displayName = displayName,
        email = user.email.orEmpty(),
        photoUrl = profile?.photoUrl ?: user.photoUrl?.toString(),
        isAdmin = isAdmin,
        isDarkMode = isDarkMode,
        onToggleDarkMode = onToggleDarkMode,
        isBusy = isBusy,
        isRefreshing = isRefreshing,
        onRefresh = vm::refreshData,
        onResetDatabase = vm::resetDatabase,
        billingState = billingState,
        billingCompletedTick = billingCompletedTick,
        resolvePriceLabel = { course ->
            val playPrice = productsMap[course.playProductId]
                ?.oneTimePurchaseOfferDetails
                ?.formattedPrice
            playPrice?.takeIf { it.isNotBlank() } ?: course.priceLabel.ifBlank { "Paid" }
        },
        onClearBillingState = billingManager::clearState,
        snackbarMessage = snackbarMessage,
        onClearSnackbar = vm::clearSnackbar,
        profile = profile,
        coursesState = coursesState,
        enrollmentsState = enrollmentsState,
        enrolledCourses = enrolledCourses,
        activeCourse = activeCourse,
        homeSubjectsState = homeSubjectsState,
        selectedSubjectsState = selectedSubjectsState,
        selectedSubSubjectsState = selectedSubSubjectsState,
        selectedChaptersState = selectedChaptersState,
        selectedSubChaptersState = selectedSubChaptersState,
        selectedLessonsState = selectedLessonsState,
        selectedExamsState = selectedExamsState,
        selectedChapterQnaState = selectedChapterQnaState,
        examAttemptsState = examAttemptsState,
        allUsersState = allUsersState,
        allEnrollmentsState = allEnrollmentsState,
        allExamAttemptsState = allExamAttemptsState,
        onSelectCourse = vm::selectCourse,
        onSelectSubject = vm::selectSubject,
        onSelectSubSubject = vm::selectSubSubject,
        onSelectChapter = vm::selectChapter,
        onSwitchActiveCourse = { vm.switchActiveCourse(it.id) },
        onEnroll = { course, onDone ->
            if (course.isPaid) {
                val hostActivity = activity
                if (hostActivity != null) {
                    billingManager.launchPurchase(hostActivity, course)
                } else {
                    billingManager.clearState()
                }
            } else {
                vm.enrollInCourse(
                    course = course,
                    purchaseToken = null,
                    playProductId = null,
                    pricePaidLabel = "Free",
                    onEnrolled = onDone
                )
            }
        },
        onRecordExamAttempt = vm::recordExamAttempt,
        onSaveCourse = vm::saveCourse,
        onDuplicateCourse = vm::duplicateCourse,
        onSwapCourseOrder = vm::swapCourseOrder,
        onDeleteCourse = vm::deleteCourse,
        onSaveSubject = vm::saveSubject,
        onSwapSubjectOrder = vm::swapSubjectOrder,
        onDeleteSubject = vm::deleteSubject,
        onSaveSubSubject = vm::saveSubSubject,
        onSwapSubSubjectOrder = vm::swapSubSubjectOrder,
        onDeleteSubSubject = vm::deleteSubSubject,
        onSaveChapter = vm::saveChapter,
        onSwapChapterOrder = vm::swapChapterOrder,
        onDeleteChapter = vm::deleteChapter,
        onSaveSubChapter = vm::saveSubChapter,
        onSwapSubChapterOrder = vm::swapSubChapterOrder,
        onDeleteSubChapter = vm::deleteSubChapter,
        onSaveLesson = vm::saveLesson,
        onSwapLessonOrder = vm::swapLessonOrder,
        onDeleteLesson = vm::deleteLesson,
        onSaveChapterQna = vm::saveChapterQna,
        onSwapChapterQnaOrder = vm::swapChapterQnaOrder,
        onDeleteChapterQna = vm::deleteChapterQna,
        onSaveExam = vm::saveExam,
        onDeleteExam = vm::deleteExam,
        onLoadStarterCurriculum = vm::loadStarterCurriculum,
        onSignOut = { signOutUser(credentialManager, scope) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EduWorldShellContent(
    displayName: String,
    email: String,
    photoUrl: String?,
    isAdmin: Boolean,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    isBusy: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onResetDatabase: () -> Unit,
    billingState: BillingUiState,
    billingCompletedTick: Int,
    resolvePriceLabel: (Course) -> String?,
    onClearBillingState: () -> Unit,
    snackbarMessage: String?,
    onClearSnackbar: () -> Unit,
    profile: UserProfile?,
    coursesState: UiState<List<Course>>,
    enrollmentsState: UiState<List<Enrollment>>,
    enrolledCourses: List<Course>,
    activeCourse: Course?,
    homeSubjectsState: UiState<List<Subject>>,
    selectedSubjectsState: UiState<List<Subject>>,
    selectedSubSubjectsState: UiState<List<SubSubject>>,
    selectedChaptersState: UiState<List<Chapter>>,
    selectedSubChaptersState: UiState<List<SubChapter>>,
    selectedLessonsState: UiState<List<Lesson>>,
    selectedExamsState: UiState<List<Exam>>,
    selectedChapterQnaState: UiState<List<ChapterQna>>,
    examAttemptsState: UiState<List<ExamAttempt>>,
    allUsersState: UiState<List<UserProfile>>,
    allEnrollmentsState: UiState<List<Enrollment>>,
    allExamAttemptsState: UiState<List<ExamAttempt>>,
    onSelectCourse: (String) -> Unit,
    onSelectSubject: (String, String) -> Unit,
    onSelectSubSubject: (String, String, String) -> Unit,
    onSelectChapter: (String, String, String, String) -> Unit,
    onSwitchActiveCourse: (Course) -> Unit,
    onEnroll: (Course, () -> Unit) -> Unit,
    onRecordExamAttempt: (Exam, Int, Int) -> Unit,
    onSaveCourse: (String?, String, String, String, String, Int?, Boolean, String, String) -> Unit,
    onDuplicateCourse: (Course, Int) -> Unit,
    onSwapCourseOrder: (Course, Course, Int, Int) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onSaveSubject: (String, String?, String, String, String, Int) -> Unit,
    onSwapSubjectOrder: (String, Subject, Subject, Int, Int) -> Unit,
    onDeleteSubject: (String, String, Int) -> Unit,
    onSaveSubSubject: (String, String, String?, String, String, Int) -> Unit,
    onSwapSubSubjectOrder: (String, String, SubSubject, SubSubject, Int, Int) -> Unit,
    onDeleteSubSubject: (String, String, String) -> Unit,
    onSaveChapter: (String, String, String, String?, Int, String, String, AcademicTerm) -> Unit,
    onSwapChapterOrder: (String, String, String, Chapter, Chapter) -> Unit,
    onDeleteChapter: (String, String, String, String) -> Unit,
    onSaveSubChapter: (String, String, String, String, String?, AcademicTerm, String, String, Int) -> Unit,
    onSwapSubChapterOrder: (String, String, String, String, SubChapter, SubChapter, Int, Int) -> Unit,
    onDeleteSubChapter: (String, String, String, String, String) -> Unit,
    onSaveLesson: (String, String, String, String, String?, AcademicTerm, String, Int, String?, String, String, List<ClassLink>, List<String>, Int, String) -> Unit,
    onSwapLessonOrder: (String, String, String, String, Lesson, Lesson, Int, Int) -> Unit,
    onDeleteLesson: (String, String, String, String, String) -> Unit,
    onSaveChapterQna: (String, String, String, String, String?, AcademicTerm, String, String, Int, String) -> Unit,
    onSwapChapterQnaOrder: (String, String, String, String, ChapterQna, ChapterQna, Int, Int) -> Unit,
    onDeleteChapterQna: (String, String, String, String, String) -> Unit,
    onSaveExam: (String, String, String, String, String?, AcademicTerm, String, String, Int, List<McqQuestion>, String) -> Unit,
    onDeleteExam: (String, String, String, String, String) -> Unit,
    onLoadStarterCurriculum: () -> Unit,
    onSignOut: () -> Unit
) {
    val aiVm: AiQnaViewModel = viewModel()
    val aiMessages by aiVm.messages.collectAsStateWithLifecycle()
    val aiChatState by aiVm.chatState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }
    val snackbarHostState = remember { SnackbarHostState() }
    val updateContext = LocalContext.current
    val updateScope = rememberCoroutineScope()
    var pendingUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val activeNavTabs = remember(isAdmin) {
        if (isAdmin) studentNavTabs + adminNavTab else studentNavTabs
    }

    LaunchedEffect(Unit) {
        if (AppUpdateChecker.currentBuildNumber > 0) {
            val result = AppUpdateChecker.checkForUpdate()
            if (result is UpdateCheckResult.Available &&
                !AppUpdateChecker.isBuildDismissed(updateContext, result.info.buildNumber)
            ) {
                pendingUpdate = result.info
            }
        }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin && selectedTab >= studentNavTabs.size) {
            selectedTab = 0
        }
    }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbar()
        }
    }

    LaunchedEffect(billingCompletedTick) {
        if (billingCompletedTick > 0 && overlay is AppOverlay.CourseEnroll) {
            overlay = AppOverlay.None
            selectedTab = 0
        }
    }

    val enrolledIds = (enrollmentsState as? UiState.Success)?.data?.map { it.courseId }?.toSet() ?: emptySet()
    val attempts = (examAttemptsState as? UiState.Success)?.data ?: emptyList()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!overlay.usesFullScreenChrome()) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { overlay = AppOverlay.Profile },
                                modifier = Modifier.testTag("profile_button")
                            ) {
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Open user profile",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Open user profile",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && overlay is AppOverlay.None) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        activeNavTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && overlay is AppOverlay.None) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        activeNavTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = overlay,
                        transitionSpec = {
                            if (initialState.usesFullScreenChrome() || targetState.usesFullScreenChrome()) {
                                EduMotion.mediaFadeTransform()
                            } else {
                                EduMotion.overlayContentTransform(isPop = targetState is AppOverlay.None)
                            }
                        },
                        label = "overlay_transition"
                    ) { current ->
                        when (current) {
                            is AppOverlay.Profile -> ProfileScreen(
                                profile = profile,
                                fallbackName = displayName,
                                fallbackEmail = email,
                                photoUrl = photoUrl,
                                isAdmin = isAdmin,
                                enrolledCount = enrolledIds.size,
                                recentAttempts = attempts,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = onToggleDarkMode,
                                onBack = { overlay = AppOverlay.None },
                                onOpenAdminPanel = {
                                    overlay = AppOverlay.None
                                    selectedTab = 3
                                },
                                onSignOut = {
                                    overlay = AppOverlay.None
                                    onSignOut()
                                },
                                appVersionLabel = AppUpdateChecker.currentVersionLabel,
                                isCheckingUpdate = isCheckingUpdate,
                                onCheckForUpdate = {
                                    updateScope.launch {
                                        isCheckingUpdate = true
                                        when (val res = AppUpdateChecker.checkForUpdate()) {
                                            is UpdateCheckResult.Available -> pendingUpdate = res.info
                                            is UpdateCheckResult.UpToDate ->
                                                snackbarHostState.showSnackbar("You are on the latest build (#${res.latestBuild}).")
                                            is UpdateCheckResult.Error ->
                                                snackbarHostState.showSnackbar(res.message)
                                        }
                                        isCheckingUpdate = false
                                    }
                                },
                                isRefreshing = isRefreshing,
                                onRefresh = onRefresh
                            )

                            is AppOverlay.CourseEnroll -> CourseEnrollScreen(
                                course = current.course,
                                isBusy = isBusy,
                                resolvedPriceLabel = resolvePriceLabel(current.course),
                                billingState = billingState,
                                onBack = {
                                    onClearBillingState()
                                    overlay = AppOverlay.None
                                },
                                onConfirmEnroll = {
                                    onEnroll(current.course) {
                                        overlay = AppOverlay.None
                                        selectedTab = 0
                                    }
                                }
                            )

                            is AppOverlay.CourseSubjects -> CourseSubjectsScreen(
                                course = current.course,
                                subjectsState = selectedSubjectsState,
                                onBack = { overlay = AppOverlay.None },
                                onSelectSubject = { subj ->
                                    onSelectSubject(current.course.id, subj.id)
                                    overlay = AppOverlay.SubSubjects(current.course, subj)
                                },
                                isRefreshing = isRefreshing,
                                onRefresh = onRefresh
                            )

                            is AppOverlay.SubSubjects -> SubSubjectsScreen(
                                courseTitle = current.course.title,
                                subject = current.subject,
                                subSubjectsState = selectedSubSubjectsState,
                                onBack = { overlay = AppOverlay.None },
                                onSelectSubSubject = { ss ->
                                    onSelectSubSubject(current.course.id, current.subject.id, ss.id)
                                    overlay = AppOverlay.Chapters(current.course, current.subject, ss)
                                },
                                isRefreshing = isRefreshing,
                                onRefresh = onRefresh
                            )

                            is AppOverlay.Chapters -> ChaptersScreen(
                                courseTitle = current.course.title,
                                subjectTitle = current.subject.title,
                                subSubject = current.subSubject,
                                chaptersState = selectedChaptersState,
                                onBack = {
                                    onSelectSubject(current.course.id, current.subject.id)
                                    overlay = AppOverlay.SubSubjects(current.course, current.subject)
                                },
                                onSelectChapter = { ch: Chapter, term: AcademicTerm ->
                                    onSelectChapter(current.course.id, current.subject.id, current.subSubject.id, ch.id)
                                    overlay = AppOverlay.ChapterDetail(
                                        ChapterNavContext(
                                            courseId = current.course.id,
                                            courseTitle = current.course.title,
                                            subjectId = current.subject.id,
                                            subjectTitle = current.subject.title,
                                            subSubjectId = current.subSubject.id,
                                            subSubjectTitle = current.subSubject.title,
                                            chapterId = ch.id,
                                            chapterNumber = ch.chapterNumber,
                                            chapterTitle = ch.title,
                                            term = term
                                        )
                                    )
                                },
                                isRefreshing = isRefreshing,
                                onRefresh = onRefresh
                            )

                            is AppOverlay.ChapterDetail -> ChapterDetailScreen(
                                ctx = current.ctx,
                                subChaptersState = selectedSubChaptersState,
                                lessonsState = selectedLessonsState,
                                examsState = selectedExamsState,
                                chapterQnaState = selectedChapterQnaState,
                                examAttemptsState = examAttemptsState,
                                onBack = {
                                    onSelectSubSubject(current.ctx.courseId, current.ctx.subjectId, current.ctx.subSubjectId)
                                    overlay = AppOverlay.Chapters(
                                        course = Course(id = current.ctx.courseId, title = current.ctx.courseTitle),
                                        subject = Subject(id = current.ctx.subjectId, title = current.ctx.subjectTitle),
                                        subSubject = SubSubject(id = current.ctx.subSubjectId, title = current.ctx.subSubjectTitle)
                                    )
                                },
                                onOpenClass = { lesson ->
                                    overlay = AppOverlay.ClassLinks(lesson = lesson, returnOverlay = current)
                                },
                                onOpenStudyNotes = { lesson ->
                                    overlay = AppOverlay.StudyNotes(lesson = lesson, returnOverlay = current)
                                },
                                onRecordExamAttempt = onRecordExamAttempt,
                                isRefreshing = isRefreshing,
                                onRefresh = onRefresh
                            )

                            is AppOverlay.StudyNotes -> {
                                StudyNotesScreen(
                                    lesson = current.lesson,
                                    onOpenClass = {
                                        overlay = AppOverlay.ClassLinks(lesson = current.lesson, returnOverlay = current)
                                    },
                                    onBack = { overlay = current.returnOverlay }
                                )
                            }

                            is AppOverlay.ClassLinks -> {
                                ClassLinksScreen(
                                    lesson = current.lesson,
                                    onOpenLink = { link ->
                                        val linkTitle = link.title.ifBlank { current.lesson.title }
                                        overlay = when (link.linkType) {
                                            ClassLinkType.VIDEO -> AppOverlay.VideoPlayer(
                                                lesson = current.lesson.copy(
                                                    title = linkTitle,
                                                    videoUrl = link.url
                                                ),
                                                returnOverlay = current
                                            )
                                            ClassLinkType.PDF -> AppOverlay.PdfViewer(
                                                title = linkTitle,
                                                url = link.url,
                                                returnOverlay = current
                                            )
                                            ClassLinkType.WEB -> AppOverlay.WebViewer(
                                                title = linkTitle,
                                                url = link.url,
                                                returnOverlay = current
                                            )
                                        }
                                    },
                                    onBack = { overlay = current.returnOverlay }
                                )
                            }

                            is AppOverlay.VideoPlayer -> {
                                VideoPlayerScreen(
                                    lesson = current.lesson,
                                    onBack = { overlay = current.returnOverlay }
                                )
                            }

                            is AppOverlay.PdfViewer -> InAppPdfViewerScreen(
                                title = current.title,
                                pdfUrl = current.url,
                                onBack = { overlay = current.returnOverlay }
                            )

                            is AppOverlay.WebViewer -> InAppWebViewerScreen(
                                title = current.title,
                                url = current.url,
                                onBack = { overlay = current.returnOverlay }
                            )

                            is AppOverlay.None -> {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        EduMotion.tabContentTransform(forward = targetState >= initialState)
                                    },
                                    label = "bottom_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        0 -> HomeScreen(
                                            isAdmin = isAdmin,
                                            enrolledCourses = enrolledCourses,
                                            activeCourse = activeCourse,
                                            homeSubjectsState = homeSubjectsState,
                                            onSwitchCourse = onSwitchActiveCourse,
                                            onOpenSubject = { course, subj ->
                                                onSelectSubject(course.id, subj.id)
                                                overlay = AppOverlay.SubSubjects(course, subj)
                                            },
                                            onGoToCoursesTab = { selectedTab = 1 },
                                            onOpenAdminPanel = { selectedTab = 3 },
                                            isRefreshing = isRefreshing,
                                            onRefresh = onRefresh
                                        )

                                        1 -> CoursesScreen(
                                            coursesState = coursesState,
                                            enrolledCourseIds = enrolledIds,
                                            onSelectCourseToEnroll = { course ->
                                                onClearBillingState()
                                                overlay = AppOverlay.CourseEnroll(course)
                                            },
                                            isRefreshing = isRefreshing,
                                            onRefresh = onRefresh
                                        )

                                        2 -> QnaScreen(
                                            activeCourseTitle = activeCourse?.title,
                                            aiMessages = aiMessages,
                                            aiChatState = aiChatState,
                                            onAskAiTutor = aiVm::askTutor,
                                            onClearAiChat = aiVm::clearChat,
                                            onDismissAiError = aiVm::clearChatError
                                        )

                                        else -> if (isAdmin) {
                                            AdminPanelScreen(
                                                coursesState = coursesState,
                                                subjectsState = selectedSubjectsState,
                                                subSubjectsState = selectedSubSubjectsState,
                                                chaptersState = selectedChaptersState,
                                                subChaptersState = selectedSubChaptersState,
                                                lessonsState = selectedLessonsState,
                                                examsState = selectedExamsState,
                                                chapterQnaState = selectedChapterQnaState,
                                                allUsersState = allUsersState,
                                                allEnrollmentsState = allEnrollmentsState,
                                                allExamAttemptsState = allExamAttemptsState,
                                                isBusy = isBusy,
                                                onSelectCourse = onSelectCourse,
                                                onSelectSubject = onSelectSubject,
                                                onSelectSubSubject = onSelectSubSubject,
                                                onSelectChapter = onSelectChapter,
                                                onSaveCourse = onSaveCourse,
                                                onDuplicateCourse = onDuplicateCourse,
                                                onSwapCourseOrder = onSwapCourseOrder,
                                                onDeleteCourse = onDeleteCourse,
                                                onSaveSubject = onSaveSubject,
                                                onSwapSubjectOrder = onSwapSubjectOrder,
                                                onDeleteSubject = onDeleteSubject,
                                                onSaveSubSubject = onSaveSubSubject,
                                                onSwapSubSubjectOrder = onSwapSubSubjectOrder,
                                                onDeleteSubSubject = onDeleteSubSubject,
                                                onSaveChapter = onSaveChapter,
                                                onSwapChapterOrder = onSwapChapterOrder,
                                                onDeleteChapter = onDeleteChapter,
                                                onSaveSubChapter = onSaveSubChapter,
                                                onSwapSubChapterOrder = onSwapSubChapterOrder,
                                                onDeleteSubChapter = onDeleteSubChapter,
                                                onSaveLesson = onSaveLesson,
                                                onSwapLessonOrder = onSwapLessonOrder,
                                                onDeleteLesson = onDeleteLesson,
                                                onSaveChapterQna = onSaveChapterQna,
                                                onSwapChapterQnaOrder = onSwapChapterQnaOrder,
                                                onDeleteChapterQna = onDeleteChapterQna,
                                                onSaveExam = onSaveExam,
                                                onDeleteExam = onDeleteExam,
                                                onLoadStarterCurriculum = onLoadStarterCurriculum,
                                                onClose = { selectedTab = 0 },
                                                showBackAtRoot = false,
                                                isRefreshing = isRefreshing,
                                                onRefresh = onRefresh,
                                                onResetDatabase = onResetDatabase
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val available = pendingUpdate
        if (available != null) {
            UpdateAvailableDialog(
                update = available,
                onDownload = {
                    val opened = AppUpdateChecker.openDownloadInBrowser(updateContext, available.downloadUrl)
                    pendingUpdate = null
                    if (!opened) {
                        updateScope.launch {
                            snackbarHostState.showSnackbar("Could not open browser to download update.")
                        }
                    }
                },
                onLater = {
                    AppUpdateChecker.dismissBuild(updateContext, available.buildNumber)
                    pendingUpdate = null
                }
            )
        }
    }
}
