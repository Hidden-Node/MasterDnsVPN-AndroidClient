// ==============================================================================
// MasterDnsVPN - Mobile Bridge
// Thin wrapper around the Go client for Android via gomobile.
// No client logic is modified - this only calls the existing API.
// ==============================================================================

package mobile

import (
	"context"
	"encoding/json"
	"fmt"
	"os"
	"path/filepath"
	"sort"
	"sync"
	"time"

	"masterdnsvpn-go/internal/client"
	"masterdnsvpn-go/internal/config"
	"masterdnsvpn-go/mobile/tun"
)

var (
	mu         sync.Mutex
	vpnClient  *client.Client
	cancelFunc context.CancelFunc
	running    bool
	clientDone chan struct{} // closed when app.Run(ctx) returns
)

// Bandwidth holds upload and download counters for gomobile bindings.
type Bandwidth struct {
	Up   int64
	Down int64
}

// StartClient starts the MasterDnsVPN client with the given config and log paths.
func StartClient(configPath string, logPath string) error {
	mu.Lock()
	if running {
		mu.Unlock()
		return fmt.Errorf("client is already running")
	}
	mu.Unlock()

	dir := filepath.Dir(configPath)
	if err := os.MkdirAll(dir, 0755); err != nil {
		return fmt.Errorf("failed to create config directory: %w", err)
	}

	app, err := client.Bootstrap(configPath, logPath, config.ClientConfigOverrides{})
	if err != nil {
		return fmt.Errorf("client bootstrap failed: %w", err)
	}

	ctx, cancel := context.WithCancel(context.Background())
	done := make(chan struct{})

	mu.Lock()
	vpnClient = app
	tun.SetGvisorClient(vpnClient)
	cancelFunc = cancel
	clientDone = done
	running = true
	mu.Unlock()

	runErr := app.Run(ctx)

	// Signal that the client has fully stopped BEFORE clearing state.
	// StopClient waits on this channel to know it's safe to tear down the
	// gVisor bridge.
	close(done)

	mu.Lock()
	running = false
	vpnClient = nil
	tun.SetGvisorClient(nil)
	cancelFunc = nil
	clientDone = nil
	mu.Unlock()

	return runErr
}

// StopClient gracefully stops the running client.
// Order: cancel Go context first (stops traffic), wait for client to drain,
// THEN stop the gVisor bridge (no more goroutines writing to it).
func StopClient() {
	// 1. Cancel context — tells app.Run(ctx) to shut down.
	mu.Lock()
	cancel := cancelFunc
	done := clientDone
	cancelFunc = nil
	mu.Unlock()

	if cancel != nil {
		cancel()
	}

	// 2. Wait for the Go client to fully stop (with timeout).
	//    This ensures no goroutine is writing to the gVisor bridge
	//    when we tear it down in step 3.
	if done != nil {
		select {
		case <-done:
		case <-time.After(3 * time.Second):
		}
	}

	// 3. NOW it's safe to stop the gVisor bridge — no traffic flowing.
	StopTunGvisor()
}

// IsRunning returns true if the client is currently running.
func IsRunning() bool {
	mu.Lock()
	defer mu.Unlock()
	return running
}

// StartTunGvisor starts the gVisor TUN bridge (see mobile/tun).
// logPath is the same Go-core log file path the service passes to
// StartClient — bridge lines are appended there so they reach the in-app
// Logs tab via the existing tailLogFile (no logcat needed on-device).
func StartTunGvisor(tunFd int64, mtu int64, socksAddr string, socksUser string, socksPass string, logPath string) error {
	return tun.StartTunGvisor(tunFd, mtu, socksAddr, socksUser, socksPass, logPath)
}

// StopTunGvisor stops the gVisor TUN bridge. Safe to call multiple times.
func StopTunGvisor() { tun.StopTunGvisor() }

// GetGvisorBandwidth returns gVisor bridge upload/download counters.
func GetGvisorBandwidth() *Bandwidth {
	up, down := tun.GvisorBandwidth()
	return &Bandwidth{Up: up, Down: down}
}

type runtimeResolverItem struct {
	Key            string  `json:"key"`
	Resolver       string  `json:"resolver"`
	Domain         string  `json:"domain"`
	Sent           uint64  `json:"sent"`
	Acked          uint64  `json:"acked"`
	Lost           uint64  `json:"lost"`
	LossPercent    float64 `json:"lossPercent"`
	AvgRttMs       int64   `json:"avgRttMs"`
	Speed          string  `json:"speed"`
	SpeedEstimated bool    `json:"speedEstimated"`
	Score          float64 `json:"score"`
	HasScore       bool    `json:"hasScore"`
	Tier           string  `json:"tier"`
	ActiveStreams  int     `json:"activeStreams"`
	Status         string  `json:"status"`
	UploadMTU      int     `json:"uploadMtu"`
	DownloadMTU    int     `json:"downloadMtu"`
}

type runtimeStatsPayload struct {
	Running           bool                  `json:"running"`
	SessionReady      bool                  `json:"sessionReady"`
	ActiveCount       int                   `json:"activeCount"`
	StandbyCount      int                   `json:"standbyCount"`
	TotalCount        int                   `json:"totalCount"`
	SyncedUploadMTU   int                   `json:"syncedUploadMtu"`
	SyncedDownloadMTU int                   `json:"syncedDownloadMtu"`
	ConfiguredPaths   int                   `json:"configuredPaths"`
	CompletedAttempts int                   `json:"completedAttempts"`
	RemainingUntested int                   `json:"remainingUntested"`
	DistinctQualified int                   `json:"distinctQualified"`
	FirstPassComplete bool                  `json:"firstPassComplete"`
	TotalSent         uint64                `json:"totalSent"`
	TotalAcked        uint64                `json:"totalAcked"`
	TotalLost         uint64                `json:"totalLost"`
	OverallLossPct    float64               `json:"overallLossPct"`
	ActiveStreams     int                   `json:"activeStreams"`
	Resolvers         []runtimeResolverItem `json:"resolvers"`
}

func buildRuntimeResolverItem(s client.ResolverStatsSnapshot, status string) runtimeResolverItem {
	avgRttMs := int64(-1)
	if s.AverageRTT > 0 {
		avgRttMs = s.AverageRTT.Milliseconds()
	}

	speed := "n/a"
	speedEstimated := false
	score := 0.0
	hasScore := false
	tier, _ := client.ResolverQualityTier(0.0)

	rtt := s.AverageRTT
	if rtt <= 0 {
		rtt = s.Connection.MTUResolveTime
	}
	if s.Evaluation != nil {
		ev := *s.Evaluation
		speed = client.FormatResolverSpeed(ev.ThroughputKBps)
		speedEstimated = !ev.ThroughputIsMeasured && ev.ThroughputKBps > 0
		score = ev.CompositeScore
		hasScore = true
		tier = ev.Tier
	} else if rtt > 0 {
		ev := client.EvaluateCandidateObservation(client.CandidateObservationInput{
			UploadMTUBytes:      s.Connection.UploadMTUBytes,
			DownloadMTUBytes:    s.Connection.DownloadMTUBytes,
			MTUResolveTime:      s.Connection.MTUResolveTime,
			BurstThroughputKBps: s.BurstThroughputKBps,
			LiveRTT:             s.AverageRTT,
			LiveLossRatio:       s.LossRatio,
			LiveSentCount:       s.Sent,
			LiveLostCount:       s.Lost,
		})
		speed = client.FormatResolverSpeed(ev.ThroughputKBps)
		speedEstimated = !ev.ThroughputIsMeasured && ev.ThroughputKBps > 0
		score = ev.CompositeScore
		hasScore = true
		tier = ev.Tier
	}

	resolverLabel := s.Connection.ResolverLabel
	if resolverLabel == "" {
		resolverLabel = s.Connection.Resolver
	}

	return runtimeResolverItem{
		Key:            s.Connection.Key,
		Resolver:       resolverLabel,
		Domain:         s.Connection.Domain,
		Sent:           s.Sent,
		Acked:          s.Acked,
		Lost:           s.Lost,
		LossPercent:    s.LossRatio * 100.0,
		AvgRttMs:       avgRttMs,
		Speed:          speed,
		SpeedEstimated: speedEstimated,
		Score:          score,
		HasScore:       hasScore,
		Tier:           tier,
		ActiveStreams:  s.ActiveStreams,
		Status:         status,
		UploadMTU:      s.Connection.UploadMTUBytes,
		DownloadMTU:    s.Connection.DownloadMTUBytes,
	}
}

// GetRuntimeStatsJSON returns a JSON snapshot of live resolver stats, MTU, and
// discovery coverage directly from the running Go client without log scraping.
func GetRuntimeStatsJSON() string {
	mu.Lock()
	app := vpnClient
	isRunning := running
	mu.Unlock()

	payload := runtimeStatsPayload{
		Running:   isRunning,
		Resolvers: make([]runtimeResolverItem, 0),
	}

	if app == nil {
		b, _ := json.Marshal(payload)
		return string(b)
	}

	payload.SessionReady = app.SessionReady()
	balancer := app.Balancer()
	if balancer == nil {
		b, _ := json.Marshal(payload)
		return string(b)
	}

	payload.ActiveCount = balancer.ActiveCount()
	payload.TotalCount = balancer.TotalCount()
	payload.SyncedUploadMTU, payload.SyncedDownloadMTU = balancer.SessionSynchronizedMTU()

	cov := balancer.CoverageStats()
	payload.ConfiguredPaths = cov.ConfiguredPaths
	payload.CompletedAttempts = cov.CompletedInitialAttempts
	payload.RemainingUntested = cov.RemainingUntested
	payload.DistinctQualified = cov.DistinctQualified
	payload.FirstPassComplete = cov.IsFirstPassComplete

	snapshots := balancer.GetStatsSnapshot()
	activeItems := make([]runtimeResolverItem, 0, payload.ActiveCount)
	standbyItems := make([]runtimeResolverItem, 0)

	for _, s := range snapshots {
		payload.TotalSent += s.Sent
		payload.TotalAcked += s.Acked
		payload.TotalLost += s.Lost
		payload.ActiveStreams += s.ActiveStreams

		if s.IsValid {
			activeItems = append(activeItems, buildRuntimeResolverItem(s, "ACTIVE"))
		} else if s.StandbyEligible {
			standbyItems = append(standbyItems, buildRuntimeResolverItem(s, "STANDBY"))
		}
	}

	sort.Slice(activeItems, func(i, j int) bool {
		if activeItems[i].Sent != activeItems[j].Sent {
			return activeItems[i].Sent > activeItems[j].Sent
		}
		if activeItems[i].LossPercent != activeItems[j].LossPercent {
			return activeItems[i].LossPercent < activeItems[j].LossPercent
		}
		if activeItems[i].AvgRttMs != activeItems[j].AvgRttMs {
			if activeItems[i].AvgRttMs < 0 {
				return false
			}
			if activeItems[j].AvgRttMs < 0 {
				return true
			}
			return activeItems[i].AvgRttMs < activeItems[j].AvgRttMs
		}
		return activeItems[i].Resolver < activeItems[j].Resolver
	})

	sort.Slice(standbyItems, func(i, j int) bool {
		if standbyItems[i].Sent != standbyItems[j].Sent {
			return standbyItems[i].Sent > standbyItems[j].Sent
		}
		if standbyItems[i].Score != standbyItems[j].Score {
			return standbyItems[i].Score > standbyItems[j].Score
		}
		return standbyItems[i].Resolver < standbyItems[j].Resolver
	})

	payload.ActiveCount = len(activeItems)
	payload.StandbyCount = len(standbyItems)
	if payload.TotalSent > 0 {
		payload.OverallLossPct = (float64(payload.TotalLost) / float64(payload.TotalSent)) * 100.0
	}

	payload.Resolvers = append(activeItems, standbyItems...)

	b, err := json.Marshal(payload)
	if err != nil {
		return "{}"
	}
	return string(b)
}
