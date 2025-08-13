package com.example.assignment

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob


class HomeActivity : AppCompatActivity() {
    private val job = SupervisorJob()
    private val uiScope = CoroutineScope(Dispatchers.Main + job)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val rv = findViewById<RecyclerView>(R.id.imageRecyclerView)
        rv.layoutManager = LinearLayoutManager(this)

        // Any 10 IDs you like (Picsum IDs exist roughly 0..1084)
        val ids = listOf(10, 11, 12, 13, 14, 15, 16, 17, 18, 19)
        rv.adapter = imageAdapter(ids, uiScope)
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}

