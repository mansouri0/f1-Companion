package isetb.tp4.f1companion

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.util.Log


class MainActivity : AppCompatActivity() {

    private lateinit var db: DbHelper
    private lateinit var adapter: StandingAdapter
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = DbHelper(this)
        tvStatus = findViewById(R.id.tvStatus)

        adapter = StandingAdapter(db.getAllStandings()) { standing ->
            db.setFavorite(standing.driver, !standing.favorite)
            adapter.updateData(db.getAllStandings())
        }
        findViewById<RecyclerView>(R.id.recyclerStandings).adapter = adapter

        findViewById<Button>(R.id.btnGMeter).setOnClickListener {
            startActivity(Intent(this, GMeterActivity::class.java))
        }

        loadStandings()
    }

    private fun loadStandings() {
        tvStatus.text = "Loading..."
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getDriverStandings("current")
                val list = response.mrData.standingsTable.standingsLists[0].driverStandings
                db.saveStandings(list)
                tvStatus.text = "Updated from the web"
            }catch (e: Exception) {
            Log.e("F1", "load failed", e)
            tvStatus.text = "Error: $e"
        }
            adapter.updateData(db.getAllStandings())
        }
    }
}