package w.tiktok.patcher

import android.app.Application
import w.tiktok.patcher.work.News
import w.tiktok.patcher.work.Notify

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val words = Strings.of(this)
        Notify.channels(this, words.workChannel, words.newsChannel)
        News.schedule(this)
    }
}
