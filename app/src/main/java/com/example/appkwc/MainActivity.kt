package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.card.MaterialCardView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var auth: FirebaseAuth
    private var userId: String? = null
    private var userName: String? = null
    private var userRole: String? = null
    private var userGrade: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Karol Wojtyla College"

        drawerLayout = findViewById(R.id.drawer_layout)
        val navigationView: NavigationView = findViewById(R.id.nav_view)
        navigationView.setNavigationItemSelectedListener(this)

        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        userId = intent.getStringExtra("USER_ID")
        userRole = intent.getStringExtra("USER_ROLE")
        userName = intent.getStringExtra("USER_NAME")
        userGrade = intent.getStringExtra("USER_GRADE")

        val welcomeUserTextView = findViewById<TextView>(R.id.welcomeUserTextView)
        val roleTextView = findViewById<TextView>(R.id.roleTextView)

        // Referencias a todas las tarjetas del panel
        val createUserCard = findViewById<MaterialCardView>(R.id.createUserCard)
        val coursesCard = findViewById<MaterialCardView>(R.id.coursesCard)
        val calendarCard = findViewById<MaterialCardView>(R.id.calendarCard)
        val schoolMenuCard = findViewById<MaterialCardView>(R.id.schoolMenuCard)
        val attendanceCard = findViewById<MaterialCardView>(R.id.attendanceCard)
        val studentsCard = findViewById<MaterialCardView>(R.id.studentsCard)
        val chatCard = findViewById<MaterialCardView>(R.id.chatCard)

        welcomeUserTextView.text = "Bienvenido, $userName"
        roleTextView.text = "Rol: $userRole"

        setupAdminCards(createUserCard, studentsCard)
        setupAttendanceCard(attendanceCard)
        setupCoursesCard(coursesCard)
        
        calendarCard.setOnClickListener {
            val intent = Intent(this, CalendarActivity::class.java)
            intent.putExtra("USER_ROLE", userRole)
            startActivity(intent)
        }
        schoolMenuCard.setOnClickListener {
            val intent = Intent(this, SchoolMenuActivity::class.java)
            intent.putExtra("USER_ROLE", userRole)
            startActivity(intent)
        }
        chatCard.setOnClickListener {
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("USER_ROLE", userRole)
            startActivity(intent)
        }
    }

    private fun setupAdminCards(createUserCard: MaterialCardView, studentsCard: MaterialCardView) {
        if (userRole == "Área Administrativa") {
            createUserCard.visibility = View.VISIBLE
            createUserCard.setOnClickListener { startActivity(Intent(this, CreateUserActivity::class.java)) }
            
            studentsCard.visibility = View.VISIBLE
            studentsCard.setOnClickListener { 
                val intent = Intent(this, StudentListActivity::class.java)
                intent.putExtra("USER_ROLE", userRole)
                startActivity(intent)
            }

        } else {
            createUserCard.visibility = View.GONE
            studentsCard.visibility = View.GONE
        }
    }

    private fun setupAttendanceCard(attendanceCard: MaterialCardView) {
        when (userRole) {
            "Área Administrativa", "Director" -> {
                attendanceCard.visibility = View.VISIBLE
                attendanceCard.setOnClickListener { startActivity(Intent(this, AttendanceActivity::class.java)) }
            }
            "Padre de Familia", "Alumno" -> { 
                attendanceCard.visibility = View.VISIBLE
                attendanceCard.setOnClickListener { 
                    val intent = Intent(this, MyAttendanceActivity::class.java)
                    intent.putExtra("USER_NAME", userName) 
                    startActivity(intent)
                }
            }
            else -> {
                attendanceCard.visibility = View.GONE
            }
        }
    }

    private fun setupCoursesCard(coursesCard: MaterialCardView) {
        coursesCard.setOnClickListener {
            val intent = when(userRole) {
                "Profesor" -> Intent(this, GradeSelectionActivity::class.java)
                "Alumno" -> Intent(this, CoursesActivity::class.java).apply {
                    putExtra("SELECTED_GRADE", userGrade)
                }
                else -> Intent(this, CoursesActivity::class.java)
            }
            intent.putExtra("USER_ID", userId)
            intent.putExtra("USER_ROLE", userRole)
            startActivity(intent)
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val intent = when (item.itemId) {
            R.id.nav_profile -> Intent(this, ProfileActivity::class.java)
            R.id.nav_courses -> {
                 when(userRole) {
                    "Profesor" -> Intent(this, GradeSelectionActivity::class.java)
                    "Alumno" -> Intent(this, CoursesActivity::class.java).apply {
                        putExtra("SELECTED_GRADE", userGrade)
                    }
                    else -> Intent(this, CoursesActivity::class.java)
                }
            }
            R.id.nav_students -> Intent(this, StudentListActivity::class.java)
            R.id.nav_calendar -> Intent(this, CalendarActivity::class.java)
            R.id.nav_school_menu -> Intent(this, SchoolMenuActivity::class.java)
            R.id.nav_chat -> Intent(this, ChatActivity::class.java)
            R.id.nav_attendance -> {
                if (userRole == "Área Administrativa" || userRole == "Director") {
                    Intent(this, AttendanceActivity::class.java)
                } else {
                    Intent(this, MyAttendanceActivity::class.java).apply {
                        putExtra("USER_NAME", userName)
                    }
                }
            }
            R.id.nav_logout -> {
                auth.signOut()
                val logoutIntent = Intent(this, LoginActivity::class.java)
                logoutIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(logoutIntent)
                finish()
                null
            }
            else -> null
        }

        if (intent != null) {
            intent.putExtra("USER_ID", userId)
            intent.putExtra("USER_ROLE", userRole)
            startActivity(intent)
        }

        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}
