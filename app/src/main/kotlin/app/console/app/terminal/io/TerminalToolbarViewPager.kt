package app.console.app.terminal.io

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import app.console.R
import app.console.app.ConsoleActivity
import app.console.shared.console.extrakeys.ExtraKeysView

object TerminalToolbarViewPager {

    class PageAdapter(
        private val mActivity: ConsoleActivity,
        private var mSavedTextInput: String?
    ) : PagerAdapter() {

        override fun getCount(): Int = 3

        override fun isViewFromObject(view: View, `object`: Any): Boolean {
            return view === `object`
        }

        override fun instantiateItem(collection: ViewGroup, position: Int): Any {
            val inflater = LayoutInflater.from(mActivity)
            val layout: View
            if (position == 0 || position == 1) {
                layout = inflater.inflate(R.layout.view_terminal_toolbar_extra_keys, collection, false)
                val extraKeysView = layout as ExtraKeysView
                val client = mActivity.getConsoleTerminalExtraKeys(position)
                extraKeysView.extraKeysViewClient = client
                extraKeysView.setButtonTextAllCaps(mActivity.properties?.shouldExtraKeysTextBeAllCaps() == true)
                mActivity.setExtraKeysView(extraKeysView, position)
                extraKeysView.reload(
                    client?.getExtraKeysInfo(),
                    mActivity.terminalToolbarDefaultHeight
                )

                // apply extra keys fix if enabled in prefs
                if (mActivity.properties?.isUsingFullScreen() == true && mActivity.properties?.isUsingFullScreenWorkAround() == true) {
                    FullScreenWorkAround.apply(mActivity)
                }
            } else {
                layout = inflater.inflate(R.layout.view_terminal_toolbar_text_input, collection, false)

                val backButton = layout.findViewById<Button>(R.id.terminal_toolbar_text_input_button)
                backButton.setOnClickListener {
                    mActivity.terminalToolbarViewPager?.setCurrentItem(0, true)
                }

                val editText = layout.findViewById<EditText>(R.id.terminal_toolbar_text_input)

                if (mSavedTextInput != null) {
                    editText.setText(mSavedTextInput)
                    mSavedTextInput = null
                }

                editText.setOnEditorActionListener { _, _, _ ->
                    val session = mActivity.currentSession
                    if (session != null) {
                        if (session.isRunning) {
                            var textToSend = editText.text.toString()
                            if (textToSend.isEmpty()) textToSend = "\r"
                            session.write(textToSend)
                        } else {
                            mActivity.consoleTerminalSessionClient?.removeFinishedSession(session)
                        }
                        editText.setText("")
                    }
                    true
                }
            }
            collection.addView(layout)
            return layout
        }

        override fun destroyItem(collection: ViewGroup, position: Int, view: Any) {
            collection.removeView(view as View)
        }
    }

    class OnPageChangeListener(
        private val mActivity: ConsoleActivity,
        private val mTerminalToolbarViewPager: ViewPager
    ) : ViewPager.SimpleOnPageChangeListener() {

        override fun onPageSelected(position: Int) {
            mActivity.setTerminalToolbarHeight()
            if (position == 0 || position == 1) {
                mActivity.terminalView.requestFocus()
            } else {
                val editText = mTerminalToolbarViewPager.findViewById<EditText>(R.id.terminal_toolbar_text_input)
                editText?.requestFocus()
            }
        }
    }
}
