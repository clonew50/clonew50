package com.clonew50.ytdl.ui.downloads

import android.annotation.SuppressLint
import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.WorkManager
import com.clonew50.ytdl.R
import com.clonew50.ytdl.util.cutscene.CutSceneFx
import com.clonew50.ytdl.util.AnimationUtil
import com.clonew50.ytdl.database.models.DownloadItem
import com.clonew50.ytdl.database.viewmodel.DownloadViewModel
import com.clonew50.ytdl.ui.adapter.ActiveDownloadAdapter
import com.clonew50.ytdl.util.Extensions.forceFastScrollMode
import com.clonew50.ytdl.util.NotificationUtil
import com.clonew50.ytdl.util.WorkerEventBus
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class ActiveDownloadsFragment : Fragment(), ActiveDownloadAdapter.OnItemClickListener {
    private var fragmentView: View? = null
    private var activity: Activity? = null
    private lateinit var downloadViewModel : DownloadViewModel

    //private lateinit var activeDownloadsLinear: LinearLayout
    private lateinit var activeRecyclerView : RecyclerView
    private lateinit var activeDownloads : ActiveDownloadAdapter

    private lateinit var notificationUtil: NotificationUtil
    private lateinit var noResults: RelativeLayout
    private lateinit var workManager: WorkManager
    private lateinit var preferences: SharedPreferences


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        fragmentView = inflater.inflate(R.layout.fragment_active, container, false)
        return fragmentView
    }

    @OptIn(ExperimentalBadgeUtils::class)
    @SuppressLint("NotifyDataSetChanged", "RestrictedApi")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        activity = getActivity()
        notificationUtil = NotificationUtil(requireContext())
        downloadViewModel = ViewModelProvider(this)[DownloadViewModel::class.java]
        workManager = WorkManager.getInstance(requireContext())
        preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())

        activeDownloads = ActiveDownloadAdapter(this,requireActivity())
        activeRecyclerView = view.findViewById(R.id.download_recyclerview)
        activeRecyclerView.forceFastScrollMode()
        activeRecyclerView.adapter = activeDownloads
        AnimationUtil.installListEntrance(activeRecyclerView)
        activeRecyclerView.layoutManager = GridLayoutManager(context, resources.getInteger(R.integer.grid_size))

        noResults = view.findViewById(R.id.no_results)
        // w50: empty state pops in with a gentle overshoot instead of just appearing
        AnimationUtil.popInWhenVisible(noResults)

        downloadViewModel.pausedAllDownloads.observe(viewLifecycleOwner) { value ->
            if (value == DownloadViewModel.PausedAllDownloadsState.PAUSE || value == DownloadViewModel.PausedAllDownloadsState.RESUME) {
                activeDownloads.notifyDataSetChanged()
            }
        }

        lifecycleScope.launch {
            downloadViewModel.activePausedDownloads.collectLatest {
                noResults.isVisible = it.isEmpty()
                activeDownloads.submitList(it)
                activeRecyclerView.scrollTo(0,0)

                if (it.isEmpty()) {
                    requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }


        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                WorkerEventBus.events.collectLatest { event ->
                    val progressBar = requireView().findViewWithTag<LinearProgressIndicator>("${event.downloadItemID}##progress")
                    val outputText = requireView().findViewWithTag<TextView>("${event.downloadItemID}##output")

                    requireActivity().runOnUiThread {
                        try {
                            progressBar?.setProgressCompat(event.progress, true)
                            outputText?.text = event.output
                        }catch (ignored: Exception) {}
                    }
                }
            }
        }

        // app open animation: build the screen element by element + press feedback
        view.post {
            AnimationUtil.staggerChildrenIn(view)
            AnimationUtil.applyPressAnimations(view)
        }
    }


    override fun onCancelClick(itemID: Long) {
        CutSceneFx.slice(requireActivity(), CutSceneFx.findByTag(activeRecyclerView, "$itemID##card")) {
            lifecycleScope.launch {
                withContext(Dispatchers.IO){
                    downloadViewModel.cancelDownload(itemID)
                }
            }
        }
    }

    override fun onOutputClick(item: DownloadItem) {
        if (item.logID != null && item.logID != 0L) {
            val bundle = Bundle()
            bundle.putLong("logID", item.logID!!)
            findNavController().navigate(
                R.id.downloadLogFragment,
                bundle
            )
        }
    }

    override fun onPauseClick(itemID: Long) {
        CutSceneFx.pauseFx(requireActivity(), CutSceneFx.findByTag(activeRecyclerView, "$itemID##card"))
        lifecycleScope.launch {
            withContext(Dispatchers.IO){
                downloadViewModel.pauseDownload(itemID)
            }
        }
    }

    override fun onResumeClick(itemID: Long) {
        CutSceneFx.resumeFx(requireActivity(), CutSceneFx.findByTag(activeRecyclerView, "$itemID##card"))
        downloadViewModel.resumeDownload(itemID)
        //activeRecyclerView.smoothScrollToPosition(0)
    }

}