'use client';

import React, { useState, useEffect, useRef, useCallback } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import {
  Sparkles,
  Search,
  ArrowRight,
  X as CloseIcon,
  AlertCircle,
  CheckCircle2,
  Loader2,
  ShieldCheck,
  TrendingUp,
  Lightbulb,
  FlaskConical,
  FileText,
  FileSpreadsheet,
  ExternalLink,
  RotateCcw,
  Layers,
  Database,
  SearchCheck,
  Eye,
  Heart,
  MessageSquare,
  Users,
  Percent,
  RefreshCw,
  Copy,
  Check,
  Award,
} from 'lucide-react';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { useWorkspace } from '@/components/layout/WorkspaceContext';

export type AnalysisMachineState =
  | 'IDLE'
  | 'INPUT_ACTIVE'
  | 'VALIDATING'
  | 'FETCHING'
  | 'QUALITY_CHECK'
  | 'ANALYSING'
  | 'GENERATING_INSIGHTS'
  | 'BUILDING_DASHBOARD'
  | 'COMPLETED'
  | 'FAILED';

interface StageLayerMeta {
  num: string;
  key: string;
  backendStages: string[];
  label: string;
  subtitle: string;
  icon: React.ComponentType<{ className?: string }>;
  accent: string;
}

const PROCESSING_LAYERS: StageLayerMeta[] = [
  {
    num: '01',
    key: 'IDENTIFY',
    backendStages: ['VALIDATING_LINK', 'IDENTIFYING_PLATFORM'],
    label: 'Finding your profile or post.',
    subtitle: 'Checking your link and spotting whether it is a channel, video, or post.',
    icon: SearchCheck,
    accent: 'from-cyan-400 to-blue-500',
  },
  {
    num: '02',
    key: 'RETRIEVE',
    backendStages: ['RETRIEVING_DATA'],
    label: 'Gathering your latest public stats.',
    subtitle: 'Pulling recent views, likes, comments, and uploads straight from the platform.',
    icon: Database,
    accent: 'from-blue-500 to-indigo-500',
  },
  {
    num: '03',
    key: 'QUALITY',
    backendStages: ['VALIDATING_DATA'],
    label: 'Double-checking every number.',
    subtitle: 'Making sure all numbers are fresh, accurate, and ready to compare fairly.',
    icon: ShieldCheck,
    accent: 'from-indigo-400 to-violet-500',
  },
  {
    num: '04',
    key: 'ANALYSE',
    backendStages: ['ANALYSING'],
    label: 'Spotting what works best for you.',
    subtitle: 'Comparing your standout hits against your typical recent performance.',
    icon: TrendingUp,
    accent: 'from-violet-500 to-fuchsia-500',
  },
  {
    num: '05',
    key: 'DIAGNOSE',
    backendStages: ['DIAGNOSING'],
    label: 'Finding out why some posts take off.',
    subtitle: 'Highlighting what stands out and pointing out helpful things to keep in mind.',
    icon: Layers,
    accent: 'from-fuchsia-500 to-pink-500',
  },
  {
    num: '06',
    key: 'INSIGHTS',
    backendStages: ['GENERATING_INSIGHTS'],
    label: 'Crafting clear next steps for you.',
    subtitle: 'Turning patterns into simple, practical ideas you can try on your very next post.',
    icon: Lightbulb,
    accent: 'from-pink-500 to-rose-400',
  },
  {
    num: '07',
    key: 'DASHBOARD',
    backendStages: ['BUILDING_DASHBOARD'],
    label: 'Your growth dashboard is ready.',
    subtitle: 'Putting together your summary, charts, and glowing growth recommendations.',
    icon: Sparkles,
    accent: 'from-cyan-300 to-emerald-400',
  },
];

interface JobContentItem {
  content_id?: string;
  title?: string;
  published_at?: string;
  thumbnail_url?: string;
  permalink?: string;
  views?: number | null;
  likes?: number | null;
  comments?: number | null;
  shares?: number | null;
  engagement_rate?: number | null;
}

interface JobEvidenceItem {
  evidenceId: string;
  platform: string;
  metric: string;
  value: number | string | null;
  source: string;
  sourceApiField: string;
  period: string;
  sampleSize: number;
  calculationMethod: string;
  comparisonBaseline: string;
  confidenceLevel: string;
  status: string;
  notes: string;
}

interface JobFindingItem {
  id: string;
  findingCode: string;
  title: string;
  symptom: string;
  status: string;
  confidence: string;
  evidenceIds: string[];
  possibleExplanations: string[];
  missingInformation: string[];
  problemCategory: string;
  platform: string;
}

interface JobRecommendationItem {
  id: string;
  platform: string;
  problemCategory: string;
  title?: string;
  action: string;
  whyTest: string;
  howToImplement: string;
  identifiedOpportunity?: string;
  supportingObservation?: string;
  supportingContentEvidence?: string;
  whyUseful?: string;
  proposedChange?: string;
  exactAction?: string;
  expectedMetricToObserve?: string;
  expectedObservation?: string;
  confidenceLevel?: string;
  limitations?: string;
  primaryMetric: string;
  secondaryMetrics: string;
  evaluationWindow: string;
  evidenceIds: string[];
  evidenceStrength: string;
  priorityScore: number;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
}

interface FourModulesPayload {
  contentQuality?: {
    status?: string;
    dataSourceMode?: string;
    wordCount?: number;
    hashtags?: string[];
    mentions?: string[];
    hasMedia?: boolean;
    mediaCount?: number;
    publishedContext?: string;
    hookAssessment?: string;
    ctaAssessment?: string;
    hasQuestionOrCta?: boolean;
    source?: string;
  };
  performanceAnalytics?: {
    status?: string;
    metricScope?: string;
    privateAnalyticsNotice?: string;
    source?: string;
    freshnessTimestamp?: string;
    availableCounterCount?: number;
  };
  externalResearch?: {
    status?: string;
    hashtagsChecked?: string[];
    source?: string;
    summary?: string;
    retrievedAt?: string;
  };
}

interface JobResultPayload {
  analysisRecordId: string;
  profile: {
    platform: string;
    contentType: string;
    title: string;
    creator: string;
    description?: string | null;
    publishedAt?: string | null;
    hashtags?: string[];
    mentions?: string[];
    hasMedia?: boolean;
    wordCount?: number | null;
    thumbnailUrl?: string;
    canonicalUrl: string;
    syncedAt: string;
    retrievalStatus: string;
    isLive: boolean;
    isDemo: boolean;
  };
  performance: {
    followersOrSubscribers?: number | null;
    following?: number | null;
    postCount?: number | null;
    views?: number | null;
    impressions?: number | null;
    likes?: number | null;
    comments?: number | null;
    replies?: number | null;
    reposts?: number | null;
    quotes?: number | null;
    bookmarks?: number | null;
    videoViews?: number | null;
    sharesOrReposts?: number | null;
    engagements?: number | null;
    engagementRate?: number | null;
    engagementFormula?: string;
    contentCount?: number | null;
    medianViews?: number | null;
    medianEngagementRate?: number | null;
  };
  fourModules?: FourModulesPayload;
  retrievalMode?: string;
  analysisType?: string;
  contentAnalysis?: {
    analysisType?: string;
    postText?: string;
    wordCount?: number;
    characterCount?: number;
    hashtags?: string[];
    mentions?: string[];
    urls?: string[];
    hasQuestion?: boolean;
    hasCta?: boolean;
    emojiCount?: number;
    hasMedia?: boolean;
    publishedAt?: string | null;
    note?: string;
    hookAnalysis?: { rating?: string; summary?: string };
    messageClarity?: { rating?: string; summary?: string };
    audiencePrompt?: { present?: boolean; summary?: string };
    ctaAnalysis?: { present?: boolean; summary?: string };
    hashtagAnalysis?: { count?: number; items?: string[]; summary?: string };
    mentionAnalysis?: { count?: number; items?: string[]; summary?: string };
    mediaMetadata?: { attached?: boolean; visualInspected?: boolean; summary?: string };
    contentStructure?: { objective?: string; summary?: string };
    assessmentNotice?: string;
    qualityScores?: {
      overallScore?: number;
      grade?: string;
      hookScore?: number;
      clarityScore?: number;
      conversationScore?: number;
      discoverabilityScore?: number;
      breakdown?: Array<{ dimension: string; score: number; color: string; tip: string }>;
      scoreBasis?: string;
    };
    suggestedRewrites?: Array<{ label: string; goal: string; text: string }>;
  };
  performanceMetrics?: {
    available?: boolean;
    reason?: string;
  };
  dataCoverage?: {
    retrieved?: string[];
    unavailable?: string[];
  };
  limitations?: string[];
  contentItems: JobContentItem[];
  evidence: JobEvidenceItem[];
  findings: JobFindingItem[];
  recommendations: JobRecommendationItem[];
  aiIntelligence?: {
    executiveSummary?: string;
    provider?: string;
    model?: string;
    status?: string;
    latencyMs?: number;
    inputTokens?: number;
    outputTokens?: number;
    estimatedCostUsd?: number;
  };
  sentiment?: {
    positive?: number;
    neutral?: number;
    negative?: number;
    sample_size?: number;
    comments_sentiment?: string;
  };
  warnings?: string[];
  authorizationNote?: string;
  csvReportUrl?: string;
}

interface JobResponse {
  analysisId: string;
  ownerToken?: string;
  status: string;
  platform: string;
  contentType?: string;
  normalizedUrl?: string;
  currentStage: string;
  completedStages: string[];
  latestMessage: string;
  failureReason?: string | null;
  analysisRecordId?: string;
  result?: JobResultPayload;
}

interface CreatedExperiment {
  id: string;
  platform: string;
  proposed_action: string;
  hypothesis: string;
  baseline_metric: string;
  baseline_value: number | null;
  measurement_window_days: number;
  status: string;
}

interface DetectionPreview {
  valid: boolean;
  platform?: 'YOUTUBE' | 'X';
  urlType?: string;
  error?: string;
}

function detectClientUrl(raw: string): DetectionPreview {
  const trimmed = raw.trim();
  if (!trimmed) return { valid: false };
  const lower = trimmed.toLowerCase();

  if (lower.includes('instagram.com') || lower.includes('instagr.am')) {
    return {
      valid: false,
      error: 'Instagram is currently not supported. Please paste a YouTube or X link.',
    };
  }

  let candidate = trimmed;
  if (!candidate.startsWith('http://') && !candidate.startsWith('https://')) {
    candidate = `https://${candidate}`;
  }

  let parsed: URL;
  try {
    parsed = new URL(candidate);
  } catch {
    return { valid: false, error: 'Please enter a valid YouTube or X URL.' };
  }

  const host = parsed.hostname.toLowerCase();
  const path = parsed.pathname.replace(/\/+$/, '');
  const segs = path.split('/').filter(Boolean);

  if (host.includes('youtube.com') || host.includes('youtu.be')) {
    if (host.includes('youtu.be') && segs.length >= 1) {
      return { valid: true, platform: 'YOUTUBE', urlType: 'Video' };
    }
    if (segs[0] === 'shorts' && segs.length >= 2) {
      return { valid: true, platform: 'YOUTUBE', urlType: 'Short' };
    }
    if (segs.includes('watch') && parsed.searchParams.get('v')) {
      return { valid: true, platform: 'YOUTUBE', urlType: 'Video' };
    }
    if (segs[0]?.startsWith('@') || segs[0] === 'channel' || segs[0] === 'c' || segs[0] === 'user') {
      return { valid: true, platform: 'YOUTUBE', urlType: 'Channel' };
    }
    return {
      valid: false,
      error: 'Recognized YouTube link, but please use a channel (@name or /channel/ID) or video link.',
    };
  }

  if (host.includes('x.com') || host.includes('twitter.com')) {
    if (segs.includes('status') && segs.length >= 3) {
      return { valid: true, platform: 'X', urlType: 'Individual post' };
    }
    if (segs.length >= 1 && !['home', 'explore', 'notifications', 'messages', 'settings', 'i', 'login'].includes(segs[0])) {
      return { valid: true, platform: 'X', urlType: 'Profile' };
    }
    return {
      valid: false,
      error: 'Recognized X link, but please paste a valid profile or individual post URL.',
    };
  }

  return {
    valid: false,
    error: 'Only YouTube and X links are currently supported.',
  };
}

function mapStageToMachine(stage: string): AnalysisMachineState {
  switch (stage) {
    case 'QUEUED':
    case 'VALIDATING_LINK':
    case 'IDENTIFYING_PLATFORM':
      return 'VALIDATING';
    case 'RETRIEVING_DATA':
      return 'FETCHING';
    case 'VALIDATING_DATA':
      return 'QUALITY_CHECK';
    case 'ANALYSING':
    case 'DIAGNOSING':
      return 'ANALYSING';
    case 'GENERATING_INSIGHTS':
      return 'GENERATING_INSIGHTS';
    case 'BUILDING_DASHBOARD':
      return 'BUILDING_DASHBOARD';
    case 'COMPLETED':
    case 'PARTIALLY_COMPLETED':
      return 'COMPLETED';
    case 'FAILED':
      return 'FAILED';
    default:
      return 'VALIDATING';
  }
}

function statusPillClass(status: string) {
  switch (status) {
    case 'VERIFIED':
      return 'bg-emerald-500/20 border-emerald-400/40 text-emerald-200';
    case 'OBSERVED_PATTERN':
      return 'bg-cyan-500/20 border-cyan-400/40 text-cyan-200';
    case 'HYPOTHESIS':
      return 'bg-violet-500/20 border-violet-400/40 text-violet-200';
    case 'CONFLICTING_DATA':
      return 'bg-rose-500/20 border-rose-400/40 text-rose-200';
    case 'INSUFFICIENT_DATA':
      return 'bg-amber-500/20 border-amber-400/40 text-amber-200';
    default:
      return 'bg-slate-600/35 border-slate-400/30 text-slate-200';
  }
}

function fmtNum(val: number | null | undefined, suffix = ''): string {
  if (val === null || val === undefined || Number.isNaN(val)) return 'Not public';
  return `${Number(val).toLocaleString()}${suffix}`;
}

function cleanHumanText(input?: string | null): string {
  if (!input) return '';
  return input
    .replace(/\(\s*(?:Evidence\s*)?EV-\d+(?:\s*,\s*EV-\d+)*\s*\)/gi, '')
    .replace(/\bEvidence\s*:?\s*EV-\d+(?:\s*,\s*EV-\d+)*/gi, '')
    .replace(/\bEV-\d+\b/gi, '')
    .replace(/\bFND-\d+\b/gi, '')
    .replace(/\bYOUTUBE_DATA_API\b/gi, 'YouTube')
    .replace(/\bYOUTUBE_ANALYTICS_API\b/gi, 'YouTube Studio')
    .replace(/\bTRENDVEX_DATA_QUALITY\b/gi, 'our check')
    .replace(/\bmedian_engagement_rate_pct\b/gi, 'typical engagement rate')
    .replace(/\bengagement_rate_pct\b/gi, 'engagement rate')
    .replace(/\bmedian_views\b/gi, 'typical views')
    .replace(/\bOBSERVED_PATTERN\b/gi, 'Key Pattern')
    .replace(/\bINSUFFICIENT_DATA\b/gi, 'needs more posts')
    .replace(/\bCONFLICTING_DATA\b/gi, 'changing numbers')
    .replace(/\s{2,}/g, ' ')
    .replace(/\s+([.,;:!?])/g, '$1')
    .trim();
}

function humanStatusLabel(status?: string): string {
  switch ((status || '').toUpperCase()) {
    case 'VERIFIED':
    case 'VERIFIED_FACT':
      return 'Confirmed';
    case 'OBSERVED_PATTERN':
      return 'Key Pattern';
    case 'HYPOTHESIS':
      return 'Worth Checking';
    case 'INSUFFICIENT_DATA':
      return 'Needs More Posts';
    case 'CONFLICTING_DATA':
      return 'Numbers Changed';
    case 'UNAVAILABLE':
      return 'Private';
    case 'PENDING':
      return 'Ready to Try';
    case 'ACCEPTED':
      return 'Saved Plan';
    case 'REJECTED':
      return 'Dismissed';
    case 'PLANNED':
      return 'Planned';
    default:
      return status ? status.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase()) : 'Note';
  }
}

function humanMetricLabel(metric?: string): string {
  if (!metric) return 'Views';
  const m = metric.toLowerCase();
  if (m.includes('engagement')) return 'Engagement Rate';
  if (m.includes('retention')) return 'Watch Time';
  if (m.includes('ctr') || m.includes('thumbnail')) return 'Click-Through Rate';
  if (m.includes('comment')) return 'Comments';
  if (m.includes('like')) return 'Likes';
  if (m.includes('sub') || m.includes('follow')) return 'Audience Growth';
  if (m.includes('view')) return 'Views';
  return cleanHumanText(metric.replace(/_/g, ' '));
}

function humanPriorityBadge(score: number): { label: string; style: string } {
  if (score >= 85) {
    return {
      label: 'Top Opportunity',
      style: 'bg-gradient-to-r from-[#FA7E1E]/25 to-[#D62976]/25 border-[#FA7E1E]/50 text-[#FEDA75]',
    };
  }
  if (score >= 70) {
    return {
      label: 'High Impact Idea',
      style: 'bg-gradient-to-r from-[#962FBF]/25 to-[#D62976]/25 border-pink-400/45 text-pink-200',
    };
  }
  return {
    label: 'Worth Testing',
    style: 'bg-cyan-500/20 border-cyan-300/40 text-cyan-200',
  };
}

function humanCategoryLabel(cat?: string): string {
  switch ((cat || '').toUpperCase()) {
    case 'INCONSISTENT_PERFORMANCE':
      return 'More Consistent Views';
    case 'TOP_PERFORMER_IDENTIFIED':
      return 'Build on Your Hit';
    case 'LOW_ENGAGEMENT':
      return 'Boost Reactions';
    case 'INSUFFICIENT_SAMPLE':
      return 'Getting Started';
    case 'DATA_CONFLICT':
      return 'Fresh Check';
    case 'AI_EVIDENCE_LINKED':
      return 'Smart Growth Idea';
    default:
      return 'Content Tip';
  }
}

interface SameUiAnalysisWorkspaceProps {
  activationTick: number;
  reducedMotion?: boolean;
  embedded?: boolean;
  loadRecordId?: string | null;
  onClearLoadedRecord?: () => void;
}

export function SameUiAnalysisWorkspace({
  activationTick,
  reducedMotion = false,
  embedded = false,
  loadRecordId = null,
  onClearLoadedRecord,
}: SameUiAnalysisWorkspaceProps) {
  const { refresh: refreshWorkspace } = useWorkspace();
  const [machineState, setMachineState] = useState<AnalysisMachineState>(
    embedded ? 'INPUT_ACTIVE' : 'IDLE'
  );
  const [urlInput, setUrlInput] = useState('');
  const [inputError, setInputError] = useState<string | null>(null);
  const [detection, setDetection] = useState<DetectionPreview>({ valid: false });
  const [job, setJob] = useState<JobResponse | null>(null);
  const [dashTab, setDashTab] = useState<
    'overview' | 'content' | 'diagnosis' | 'recommendations' | 'experiments'
  >('overview');
  const [createdExperiments, setCreatedExperiments] = useState<CreatedExperiment[]>([]);
  const [notice, setNotice] = useState<string | null>(null);
  const [localRecommendations, setLocalRecommendations] = useState<JobRecommendationItem[]>([]);
  const [spotlightOpen, setSpotlightOpen] = useState(false);
  const [spotlightIndex, setSpotlightIndex] = useState(0);
  const [copiedRewriteIdx, setCopiedRewriteIdx] = useState<number | null>(null);
  const [autoShownForJob, setAutoShownForJob] = useState<string | null>(null);
  const [visualLayer, setVisualLayer] = useState(0);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [pendingTerminalJob, setPendingTerminalJob] = useState<JobResponse | null>(null);
  const runStartRef = useRef<number>(0);

  const inputRef = useRef<HTMLInputElement | null>(null);
  const eventSourceRef = useRef<EventSource | null>(null);
  const pollTimerRef = useRef<number | null>(null);
  const fxTimerRef = useRef<number | null>(null);

  const cleanupStreams = useCallback(() => {
    if (eventSourceRef.current) {
      eventSourceRef.current.close();
      eventSourceRef.current = null;
    }
    if (pollTimerRef.current) {
      window.clearInterval(pollTimerRef.current);
      pollTimerRef.current = null;
    }
    if (fxTimerRef.current) {
      window.clearInterval(fxTimerRef.current);
      fxTimerRef.current = null;
    }
  }, []);

  useEffect(() => cleanupStreams, [cleanupStreams]);

  // Smoothly activate input when user clicks "Analyse your Content"
  useEffect(() => {
    if (activationTick > 0) {
      setMachineState((prev) =>
        prev === 'IDLE' || prev === 'FAILED' ? 'INPUT_ACTIVE' : prev
      );
      window.setTimeout(() => {
        inputRef.current?.focus({ preventScroll: true });
      }, 420);
    }
  }, [activationTick]);

  // Real-time platform & URL type recognition
  useEffect(() => {
    if (!urlInput.trim()) {
      setDetection({ valid: false });
      setInputError(null);
      return;
    }
    const det = detectClientUrl(urlInput);
    setDetection(det);
    setInputError(det.valid ? null : det.error || null);
  }, [urlInput]);

  const applyJobUpdate = useCallback(
    (incoming: JobResponse) => {
      setJob(incoming);
      if (incoming.result?.recommendations) {
        setLocalRecommendations(incoming.result.recommendations);
      }

      if (incoming.status === 'FAILED') {
        cleanupStreams();
        setPendingTerminalJob(null);
        setMachineState('FAILED');
        return;
      }

      if (incoming.status === 'COMPLETED' || incoming.status === 'PARTIALLY_COMPLETED') {
        // Store real completed payload; reveal dashboard once the 10s visual stage sequence finishes
        if (eventSourceRef.current) {
          eventSourceRef.current.close();
          eventSourceRef.current = null;
        }
        if (pollTimerRef.current) {
          window.clearInterval(pollTimerRef.current);
          pollTimerRef.current = null;
        }
        setPendingTerminalJob(incoming);
        return;
      }

      setMachineState(mapStageToMachine(incoming.status));
    },
    [cleanupStreams]
  );

  // Smooth ~10-second paced 7-layer special effects sequence (never completes before real backend data arrives)
  useEffect(() => {
    if (!pendingTerminalJob && !['VALIDATING', 'FETCHING', 'QUALITY_CHECK', 'ANALYSING', 'GENERATING_INSIGHTS', 'BUILDING_DASHBOARD'].includes(machineState)) {
      return;
    }
    if (reducedMotion && pendingTerminalJob) {
      setElapsedMs(Date.now() - runStartRef.current);
      setVisualLayer(7);
      setJob(pendingTerminalJob);
      setPendingTerminalJob(null);
      setMachineState('COMPLETED');
      cleanupStreams();
      void refreshWorkspace(true);
      return;
    }

    const totalFxMs = 10000;
    const id = window.setInterval(() => {
      const elapsed = Date.now() - runStartRef.current;
      setElapsedMs(elapsed);

      const pacedLayer = Math.min(6, Math.floor(elapsed / 1400));
      setVisualLayer((prev) => Math.max(prev, pacedLayer));

      if (pendingTerminalJob && elapsed >= totalFxMs) {
        window.clearInterval(id);
        setVisualLayer(7);
        setJob(pendingTerminalJob);
        setPendingTerminalJob(null);
        setMachineState('COMPLETED');
        cleanupStreams();
        void refreshWorkspace(true);
      }
    }, 100);

    return () => window.clearInterval(id);
  }, [pendingTerminalJob, machineState, reducedMotion, cleanupStreams, refreshWorkspace]);

  const startPollingFallback = useCallback(
    (analysisId: string, ownerToken: string) => {
      if (pollTimerRef.current) return;
      const poll = async () => {
        try {
          const res = await fetch(
            `/api/analysis/jobs/${encodeURIComponent(analysisId)}?token=${encodeURIComponent(ownerToken)}`,
            { cache: 'no-store' }
          );
          if (res.ok) {
            const data: JobResponse = await res.json();
            applyJobUpdate(data);
          }
        } catch {
          // Keep retrying silently on transient errors
        }
      };
      poll();
      pollTimerRef.current = window.setInterval(poll, 1000);
    },
    [applyJobUpdate]
  );

  const handleSubmit = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    const cleaned = urlInput.trim();
    if (!cleaned) {
      setInputError('Please paste a YouTube or X link.');
      return;
    }

    const det = detectClientUrl(cleaned);
    if (!det.valid) {
      setInputError(det.error || 'Please paste a valid YouTube or X link.');
      return;
    }

    cleanupStreams();
    setNotice(null);
    setCreatedExperiments([]);
    setInputError(null);
    setPendingTerminalJob(null);
    setVisualLayer(0);
    setElapsedMs(0);
    runStartRef.current = Date.now();
    setMachineState('VALIDATING');
    setDashTab('overview');

    try {
      const res = await fetch('/api/analysis/jobs', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ socialUrl: cleaned }),
      });
      const data = await res.json();
      if (res.status === 401) {
        setMachineState('INPUT_ACTIVE');
        setInputError('Please sign in or create an account to analyse your content.');
        return;
      }
      if (!res.ok) {
        setMachineState('FAILED');
        setInputError(data.detail || 'Unable to start analysis job.');
        return;
      }

      const analysisId: string = data.analysisId;
      const ownerToken: string = data.ownerToken;
      setJob({
        analysisId,
        ownerToken,
        status: data.status || 'QUEUED',
        platform: data.platform,
        contentType: data.contentType,
        normalizedUrl: data.normalizedUrl,
        currentStage: data.status || 'QUEUED',
        completedStages: [],
        latestMessage: 'Job queued for TRENDVEX investigation.',
      });

      // Primary real-time channel: Server-Sent Events
      try {
        const es = new EventSource(
          `/api/analysis/jobs/${encodeURIComponent(analysisId)}/stream?token=${encodeURIComponent(ownerToken)}`
        );
        eventSourceRef.current = es;

        es.addEventListener('stage', (ev) => {
          try {
            const payload: JobResponse = JSON.parse((ev as MessageEvent).data);
            applyJobUpdate(payload);
          } catch {
            // ignore parse issue
          }
        });

        es.onerror = () => {
          es.close();
          eventSourceRef.current = null;
          startPollingFallback(analysisId, ownerToken);
        };
      } catch {
        startPollingFallback(analysisId, ownerToken);
      }

      // Backup safety poll after initial SSE subscribe so terminal state is never missed
      window.setTimeout(() => {
        if (eventSourceRef.current) {
          startPollingFallback(analysisId, ownerToken);
        }
      }, 2500);
    } catch {
      setMachineState('FAILED');
      setInputError('Unable to reach the TRENDVEX analysis engine. Please verify the backend is running.');
    }
  };

  useEffect(() => {
    if (
      machineState === 'COMPLETED' &&
      job?.analysisId &&
      localRecommendations.length > 0 &&
      autoShownForJob !== job.analysisId
    ) {
      setAutoShownForJob(job.analysisId);
      const t = window.setTimeout(() => {
        setSpotlightIndex(0);
        setSpotlightOpen(true);
      }, 650);
      return () => window.clearTimeout(t);
    }
  }, [machineState, job?.analysisId, localRecommendations.length, autoShownForJob]);

  // Load any saved analysis record directly into this EXACT same results UI
  useEffect(() => {
    if (!loadRecordId) return;
    let cancelled = false;
    (async () => {
      try {
        const res = await fetch(`/api/analyses/${encodeURIComponent(loadRecordId)}`, {
          cache: 'no-store',
        });
        if (!res.ok || cancelled) return;
        const rec = await res.json();
        if (cancelled || !rec?.id) return;

        const m = rec.metrics || {};
        const intel = rec.content_intelligence || {};
        const isOembed = rec.retrieval_status === 'public_oembed';
        const mappedRecs: JobRecommendationItem[] = Array.isArray(rec.recommendations)
          ? rec.recommendations.map((r: Record<string, unknown>, idx: number) => ({
              id: `saved-rec-${idx}`,
              title: String(r.action || r.goal || 'Growth Recommendation'),
              category: 'CONTENT_STRATEGY',
              evidenceSummary: String(r.evidence || ''),
              possibleReason: String(r.goal || r.limitations || ''),
              actionToTest: String(r.action || ''),
              primaryMetric: 'Engagement & reach',
              secondaryMetrics: 'Saves & replies',
              evaluationWindow: '14 days',
              evidenceIds: [],
              evidenceStrength: String(r.confidence || 'medium').toUpperCase(),
              priorityScore: 80 - idx * 5,
              status: 'PENDING',
            }))
          : [];

        const mappedJob: JobResponse = {
          analysisId: String(rec.id),
          status: isOembed ? 'PARTIALLY_COMPLETED' : 'COMPLETED',
          platform: String(rec.platform || 'youtube').toUpperCase(),
          contentType: String(rec.content_type || 'post'),
          normalizedUrl: String(rec.normalized_url || ''),
          currentStage: 'COMPLETED',
          completedStages: ['COMPLETED'],
          latestMessage: 'Saved result loaded.',
          analysisRecordId: String(rec.id),
          result: {
            analysisRecordId: String(rec.id),
            profile: {
              platform: String(rec.platform || 'youtube'),
              contentType: String(rec.content_type || 'post'),
              title: String(rec.title || rec.normalized_url || 'Saved Result'),
              creator: String(rec.creator || 'Creator'),
              description: null,
              publishedAt: rec.published_at || null,
              hashtags: Array.isArray(intel.hashtags) ? intel.hashtags : [],
              mentions: [],
              hasMedia: Boolean(rec.thumbnail_url),
              wordCount: null,
              thumbnailUrl: rec.thumbnail_url || undefined,
              canonicalUrl: String(rec.permalink || rec.normalized_url || ''),
              syncedAt: String(rec.created_at || new Date().toISOString()),
              retrievalStatus: String(rec.retrieval_status || 'live_success'),
              isLive: !rec.is_demo,
              isDemo: Boolean(rec.is_demo),
            },
            performance: {
              followersOrSubscribers: m.subscribers ?? null,
              views: m.views ?? null,
              likes: m.likes ?? null,
              comments: m.comments ?? null,
              reposts: m.reposts ?? null,
              sharesOrReposts: m.shares ?? m.reposts ?? null,
              engagements:
                m.likes != null || m.comments != null
                  ? Number(m.likes || 0) + Number(m.comments || 0) + Number(m.shares || m.reposts || 0)
                  : null,
              engagementRate: m.engagement_rate ?? null,
              engagementFormula: m.engagement_formula || undefined,
            },
            retrievalMode: isOembed ? 'PUBLIC_METADATA' : 'LIVE',
            contentAnalysis: {
              hashtags: Array.isArray(intel.hashtags) ? intel.hashtags : [],
              hasCta: Boolean(intel.cta_presence?.has_cta),
              hasQuestion: Boolean(intel.hook_clarity?.has_question),
              hasMedia: Boolean(rec.thumbnail_url),
              publishedAt: rec.published_at || null,
              hookAnalysis: {
                rating: intel.hook_clarity?.clarity_rating || 'Clear',
                summary: intel.hook_clarity?.hook_text || 'Opening line reviewed.',
              },
              messageClarity: {
                rating: intel.caption_readability?.reading_level || 'Good',
                summary: intel.caption_readability?.reading_ease_score
                  ? `Readability score: ${intel.caption_readability.reading_ease_score}/100.`
                  : 'Clear message structure.',
              },
              qualityScores: intel.caption_readability?.reading_ease_score
                ? {
                    overallScore: Math.round(Number(intel.caption_readability.reading_ease_score)),
                    grade: Number(intel.caption_readability.reading_ease_score) >= 80 ? 'A' : Number(intel.caption_readability.reading_ease_score) >= 65 ? 'B' : 'C',
                  }
                : undefined,
            },
            contentItems: [
              {
                content_id: String(rec.content_id || rec.id),
                title: String(rec.title || rec.normalized_url || 'Saved Content'),
                permalink: String(rec.permalink || rec.normalized_url || ''),
                thumbnail_url: rec.thumbnail_url || undefined,
                views: m.views ?? null,
                likes: m.likes ?? null,
                comments: m.comments ?? null,
                published_at: rec.published_at || undefined,
              },
            ],
            evidence: [],
            findings: [],
            recommendations: mappedRecs,
            sentiment: rec.sentiment || undefined,
            warnings: [],
          },
        };

        setJob(mappedJob);
        setLocalRecommendations(mappedRecs);
        setAutoShownForJob(mappedJob.analysisId);
        setDashTab('overview');
        setMachineState('COMPLETED');
      } catch {
        // Keep current view safe if saved record fails to load
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [loadRecordId]);

  const handleReset = () => {
    cleanupStreams();
    setJob(null);
    setUrlInput('');
    setInputError(null);
    setNotice(null);
    setCreatedExperiments([]);
    setLocalRecommendations([]);
    setSpotlightOpen(false);
    setSpotlightIndex(0);
    setAutoShownForJob(null);
    setPendingTerminalJob(null);
    setVisualLayer(0);
    setElapsedMs(0);
    onClearLoadedRecord?.();
    setMachineState('INPUT_ACTIVE');
    window.setTimeout(() => {
      inputRef.current?.focus({ preventScroll: true });
    }, 150);
  };

  const handleDecision = async (recId: string, decision: 'ACCEPTED' | 'REJECTED') => {
    try {
      const res = await fetch(`/api/intelligence/recommendations/${recId}/decision`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ decision }),
      });
      if (!res.ok) throw new Error();
      setLocalRecommendations((prev) =>
        prev.map((r) => (r.id === recId ? { ...r, status: decision } : r))
      );
      setNotice(
        decision === 'ACCEPTED'
          ? 'Saved to your growth plan! Ready whenever you film your next post.'
          : 'Got it — we dismissed that suggestion.'
      );
    } catch {
      setNotice('Could not save your choice right now. Please try again.');
    }
  };

  const handleCreateExperiment = async (rec: JobRecommendationItem) => {
    const perf = job?.result?.performance;
    const baselineVal =
      rec.primaryMetric.includes('engagement')
        ? perf?.medianEngagementRate ?? perf?.engagementRate ?? null
        : perf?.medianViews ?? perf?.views ?? null;

    try {
      const res = await fetch('/api/experiments', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          platform: rec.platform,
          recommendation_id: rec.id,
          problem_category: rec.problemCategory,
          problem: rec.problemCategory.replace(/_/g, ' '),
          supporting_evidence_ids: rec.evidenceIds,
          hypothesis: rec.whyTest,
          proposed_action: rec.action,
          baseline_metric: rec.primaryMetric,
          baseline_value: baselineVal,
          measurement_window_days: 14,
          primary_success_metric: rec.primaryMetric,
          secondary_metrics: rec.secondaryMetrics ? rec.secondaryMetrics.split(',').map((s) => s.trim()) : [],
        }),
      });
      if (!res.ok) throw new Error();
      const created: CreatedExperiment = await res.json();
      setCreatedExperiments((prev) => [created, ...prev]);
      setSpotlightOpen(false);
      setDashTab('experiments');
      setNotice('Added to your experiments! Check back after 2 weeks to see how it performs.');
    } catch {
      setNotice('Unable to create this experiment right now. Please try again.');
    }
  };

  const isProcessing =
    Boolean(pendingTerminalJob) ||
    [
      'VALIDATING',
      'FETCHING',
      'QUALITY_CHECK',
      'ANALYSING',
      'GENERATING_INSIGHTS',
      'BUILDING_DASHBOARD',
    ].includes(machineState);

  const result = job?.result;
  const completedStages = job?.completedStages || [];
  const activeLayerDisplay = Math.min(6, visualLayer);
  const progressPct = Math.min(
    pendingTerminalJob ? 100 : 94,
    Math.round(Math.min(elapsedMs, 10000) / 100)
  );

  return (
    <section
      id="analyse-workspace"
      className={
        embedded
          ? 'relative z-10 rounded-3xl p-5 sm:p-7 dash-embedded-workspace-prism transition-all duration-300'
          : 'relative z-10 px-4 sm:px-8 py-10 sm:py-20 border-t border-white/15 backdrop-blur-md bg-[#0a153a]/65'
      }
    >
      <div className="max-w-[1440px] mx-auto space-y-6">
        {/* Heading */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="space-y-2 max-w-2xl">
            <span
              className={
                embedded
                  ? 'inline-flex items-center gap-1.5 px-3 py-1 rounded-full dash-rainbow-pill text-xs font-semibold text-[#312e81]'
                  : 'inline-flex items-center gap-1.5 px-3 py-1 rounded-full hdr-glass text-xs font-medium text-cyan-200'
              }
            >
              <Sparkles className={`w-3.5 h-3.5 ${embedded ? 'text-pink-500' : 'text-cyan-300'}`} />
              <span>Instant Growth Insights</span>
            </span>
            <h2
              className={
                embedded
                  ? 'text-2xl sm:text-4xl font-extrabold tracking-tight text-[#0f172a]'
                  : 'text-2xl sm:text-4xl font-extrabold text-white tracking-tight'
              }
            >
              LET&apos;S UNDERSTAND YOUR SOCIAL PRESENCE.
            </h2>
            <p
              className={
                embedded
                  ? 'text-xs sm:text-sm text-slate-700 leading-relaxed'
                  : 'text-xs sm:text-sm text-slate-200/90 leading-relaxed'
              }
            >
              Paste your profile or content link and discover the data, patterns and opportunities behind your performance.
            </p>
          </div>

          <div className="flex items-center gap-2 text-[11px] shrink-0">
            <span
              className={
                embedded
                  ? 'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-white/90 border border-indigo-200/80 text-[#0f172a] font-semibold shadow-sm hover:border-pink-400 transition-all'
                  : 'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full hdr-glass text-white'
              }
            >
              <YouTubeIcon className="w-3.5 h-3.5 text-rose-500" />
              <span>YouTube</span>
            </span>
            <span
              className={
                embedded
                  ? 'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-white/90 border border-indigo-200/80 text-[#0f172a] font-semibold shadow-sm hover:border-cyan-400 transition-all'
                  : 'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full hdr-glass text-white'
              }
            >
              <XIcon className={`w-3.5 h-3.5 ${embedded ? 'text-cyan-600' : 'text-cyan-300'}`} />
              <span>X</span>
            </span>
          </div>
        </div>

        {/* ============================================================
            INPUT STATE (IDLE / INPUT_ACTIVE / FAILED)
            ============================================================ */}
        {!isProcessing && machineState !== 'COMPLETED' && (
          <div className="saas-card p-5 sm:p-8 space-y-5 shadow-2xl">
            <form onSubmit={handleSubmit} className="space-y-4">
              <div
                className={`flex flex-col sm:flex-row items-stretch sm:items-center gap-2.5 p-2 rounded-2xl border transition-all ${
                  embedded ? 'bg-white/95 shadow-[0_8px_24px_-14px_rgba(99,102,241,0.28)]' : 'bg-[#0b1638]/85'
                } ${inputError
                  ? 'border-rose-400/80'
                  : detection.valid
                    ? 'border-cyan-500/80'
                    : embedded
                      ? 'border-indigo-200/85 focus-within:border-violet-500 focus-within:shadow-[0_0_24px_-8px_rgba(168,85,247,0.45)]'
                      : 'border-white/20 focus-within:border-cyan-300'
                  }`}
              >
                <div className="flex items-center gap-2.5 flex-1 min-w-0 px-2.5 py-2">
                  <Search className={`w-4 h-4 shrink-0 ${embedded ? 'text-indigo-500' : 'text-cyan-300'}`} />
                  <input
                    ref={inputRef}
                    type="text"
                    value={urlInput}
                    onChange={(e) => {
                      setUrlInput(e.target.value);
                      if (machineState === 'IDLE' || machineState === 'FAILED') {
                        setMachineState('INPUT_ACTIVE');
                      }
                    }}
                    placeholder="Paste your YouTube or X link here..."
                    aria-label="YouTube or X URL to analyse"
                    className={`w-full bg-transparent text-sm focus:outline-none min-w-0 ${
                      embedded ? 'text-[#0f172a] placeholder-slate-500' : 'text-white placeholder-slate-300/65'
                    }`}
                  />
                  {urlInput && (
                    <button
                      type="button"
                      onClick={() => {
                        setUrlInput('');
                        setInputError(null);
                      }}
                      className={`p-1.5 rounded-lg cursor-pointer shrink-0 ${
                        embedded
                          ? 'text-slate-500 hover:text-slate-900 hover:bg-slate-100'
                          : 'text-slate-300 hover:text-white hover:bg-white/10'
                      }`}
                      aria-label="Remove link"
                    >
                      <CloseIcon className="w-4 h-4" />
                    </button>
                  )}
                </div>

                {detection.valid && detection.platform && (
                  <div className="flex items-center gap-1.5 px-2 shrink-0">
                    <span
                      className={
                        embedded
                          ? 'inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-cyan-50 border border-cyan-300 text-xs font-semibold text-cyan-800'
                          : 'inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-cyan-500/20 border border-cyan-400/40 text-xs font-medium text-cyan-100'
                      }
                    >
                      {detection.platform === 'YOUTUBE' ? (
                        <YouTubeIcon className="w-3.5 h-3.5 text-rose-500" />
                      ) : (
                        <XIcon className={`w-3.5 h-3.5 ${embedded ? 'text-cyan-600' : 'text-cyan-300'}`} />
                      )}
                      <span>{detection.platform === 'YOUTUBE' ? 'YouTube' : 'X'}</span>
                    </span>
                    <span
                      className={
                        embedded
                          ? 'px-2.5 py-1 rounded-full bg-indigo-50 border border-indigo-200 text-xs font-medium text-indigo-800'
                          : 'px-2.5 py-1 rounded-full bg-white/10 border border-white/15 text-xs text-slate-100'
                      }
                    >
                      {detection.urlType}
                    </span>
                  </div>
                )}

                <button
                  type="submit"
                  disabled={!urlInput.trim()}
                  className="dash-rainbow-active px-6 py-3 rounded-xl text-white text-xs sm:text-sm font-semibold inline-flex items-center justify-center gap-2 shadow-lg transition-all cursor-pointer disabled:opacity-75 shrink-0 hover:brightness-110"
                >
                  <span>Analyse</span>
                  <ArrowRight className="w-4 h-4" />
                </button>
              </div>

              {(inputError || job?.failureReason) && (
                <div
                  className={
                    embedded
                      ? 'p-3.5 rounded-xl bg-rose-50 border border-rose-300 text-xs text-rose-800 flex items-center gap-2'
                      : 'p-3.5 rounded-xl bg-rose-500/15 border border-rose-400/40 text-xs text-rose-100 flex items-center gap-2'
                  }
                >
                  <AlertCircle className={`w-4 h-4 shrink-0 ${embedded ? 'text-rose-500' : 'text-rose-300'}`} />
                  <span>{inputError || job?.failureReason}</span>
                </div>
              )}
            </form>

            {/* Quick Supported Format Examples */}
            <div className={`flex flex-wrap items-center gap-2 text-[11px] ${embedded ? 'text-slate-700' : 'text-slate-200'}`}>
              <span className={embedded ? 'text-slate-600 font-medium' : 'text-slate-300'}>Try a supported format:</span>
              <button
                type="button"
                onClick={() => {
                  setUrlInput('https://www.youtube.com/watch?v=dQw4w9WgXcQ');
                  setMachineState('INPUT_ACTIVE');
                }}
                className={
                  embedded
                    ? 'px-2.5 py-1 rounded-lg bg-white/95 border border-indigo-200/80 hover:border-pink-400 hover:shadow-[0_6px_16px_-6px_rgba(236,72,153,0.4)] text-[#0f172a] font-medium inline-flex items-center gap-1.5 cursor-pointer transition-all'
                    : 'px-2.5 py-1 rounded-lg hdr-glass hover:bg-white/15 text-white inline-flex items-center gap-1.5 cursor-pointer'
                }
              >
                <YouTubeIcon className="w-3 h-3 text-rose-500" />
                <span>Sample YouTube Video</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setUrlInput('https://www.youtube.com/@mkbhd');
                  setMachineState('INPUT_ACTIVE');
                }}
                className={
                  embedded
                    ? 'px-2.5 py-1 rounded-lg bg-white/95 border border-indigo-200/80 hover:border-violet-400 hover:shadow-[0_6px_16px_-6px_rgba(139,92,246,0.4)] text-[#0f172a] font-medium inline-flex items-center gap-1.5 cursor-pointer transition-all'
                    : 'px-2.5 py-1 rounded-lg hdr-glass hover:bg-white/15 text-white inline-flex items-center gap-1.5 cursor-pointer'
                }
              >
                <YouTubeIcon className="w-3 h-3 text-rose-500" />
                <span>YouTube Channel</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setUrlInput('https://x.com/OpenAI/status/1789012345678901234');
                  setMachineState('INPUT_ACTIVE');
                }}
                className={
                  embedded
                    ? 'px-2.5 py-1 rounded-lg bg-white/95 border border-indigo-200/80 hover:border-cyan-400 hover:shadow-[0_6px_16px_-6px_rgba(6,182,212,0.4)] text-[#0f172a] font-medium inline-flex items-center gap-1.5 cursor-pointer transition-all'
                    : 'px-2.5 py-1 rounded-lg hdr-glass hover:bg-white/15 text-white inline-flex items-center gap-1.5 cursor-pointer'
                }
              >
                <XIcon className={`w-3 h-3 ${embedded ? 'text-cyan-600' : 'text-cyan-300'}`} />
                <span>X Post</span>
              </button>
            </div>
          </div>
        )}

        {/* ============================================================
            7-LAYER CINEMATIC FX PROCESSING INTERFACE (~10s paced + real backend data)
            ============================================================ */}
        {isProcessing && job && (
          <div className="saas-card p-6 sm:p-8 space-y-6 shadow-2xl border-cyan-400/40 relative overflow-hidden">
            {/* Ambient scanning energy glow */}
            <div className="absolute -top-20 -right-20 w-72 h-72 rounded-full bg-gradient-to-br from-fuchsia-500/20 via-blue-500/20 to-cyan-400/20 blur-3xl pointer-events-none" />
            <div className="absolute -bottom-24 -left-20 w-72 h-72 rounded-full bg-gradient-to-tr from-orange-400/15 via-pink-500/15 to-violet-500/20 blur-3xl pointer-events-none" />

            {/* Top Header + Orbital Scanner + Elapsed Timer */}
            <div className="flex flex-wrap items-center justify-between gap-4 pb-5 border-b border-white/15 relative">
              <div className="flex items-center gap-4 min-w-0">
                <div className="relative w-14 h-14 flex items-center justify-center shrink-0">
                  <div className={`absolute inset-0 rounded-full border-2 border-transparent border-t-cyan-300 border-r-pink-400 ${reducedMotion ? '' : 'fx-radar-spin'}`} />
                  <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-indigo-500 via-purple-600 to-pink-500 flex items-center justify-center shadow-lg">
                    {job.platform === 'YOUTUBE' ? (
                      <YouTubeIcon className="w-5 h-5 text-white" />
                    ) : (
                      <XIcon className="w-4 h-4 text-white" />
                    )}
                  </div>
                </div>
                <div className="min-w-0">
                  <div className="text-xs font-mono text-cyan-300 flex items-center gap-2">
                    <span>{job.analysisId}</span>
                    <span>&middot;</span>
                    <span>{job.platform} {job.contentType || ''}</span>
                  </div>
                  <div className="text-sm sm:text-base font-bold text-white truncate max-w-md">
                    {pendingTerminalJob?.result?.profile?.title || job.normalizedUrl || urlInput}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-3 shrink-0">
                <div className="px-3.5 py-1.5 rounded-full hdr-glass font-mono text-xs text-cyan-200 flex items-center gap-2">
                  <Loader2 className={`w-3.5 h-3.5 ${reducedMotion ? '' : 'animate-spin'}`} />
                  <span>{(elapsedMs / 1000).toFixed(1)}s</span>
                  <span className="text-white/50">/</span>
                  <span className="text-white">{progressPct}%</span>
                </div>
              </div>
            </div>

            {/* Luminous Data-Packet Progress Rail */}
            <div className="space-y-2 relative">
              <div className="h-2.5 w-full rounded-full bg-white/10 overflow-hidden relative">
                <div
                  className="h-full rounded-full bg-gradient-to-r from-[#4F5BD5] via-[#962FBF] via-[#D62976] to-[#FA7E1E] transition-all duration-150"
                  style={{ width: `${progressPct}%` }}
                />
                {!reducedMotion && (
                  <div className="absolute top-0 bottom-0 w-24 bg-gradient-to-r from-transparent via-white/50 to-transparent fx-packet" />
                )}
              </div>
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <span className="text-cyan-200 font-medium">
                  {PROCESSING_LAYERS[activeLayerDisplay]?.label || job.latestMessage}
                </span>
                <span className="text-[11px] font-mono text-slate-300">
                  Step {activeLayerDisplay + 1} of 7
                </span>
              </div>
            </div>

            {/* 7 Animated Processing Layer Cards */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3.5 relative">
              {PROCESSING_LAYERS.map((layer, idx) => {
                const Icon = layer.icon;
                const isDone = idx < visualLayer || (pendingTerminalJob && idx < 6 && elapsedMs > (idx + 1) * 1400);
                const isActive = !isDone && idx === activeLayerDisplay;

                return (
                  <div
                    key={layer.key}
                    className={`p-4 rounded-2xl border transition-all duration-300 space-y-2 relative ${isDone
                      ? 'bg-emerald-500/12 border-emerald-400/45'
                      : isActive
                        ? 'fx-shimmer bg-gradient-to-br from-[#4F5BD5]/30 via-[#962FBF]/25 to-[#D62976]/25 border-cyan-300/80 shadow-[0_0_28px_rgba(56,189,248,0.28)] scale-[1.02]'
                        : 'bg-white/5 border-white/10 opacity-50'
                      }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[10px] font-mono font-bold text-cyan-200">LAYER {layer.num}</span>
                      {isDone ? (
                        <CheckCircle2 className="w-4 h-4 text-emerald-300" />
                      ) : isActive ? (
                        <Loader2 className={`w-4 h-4 text-cyan-300 ${reducedMotion ? '' : 'animate-spin'}`} />
                      ) : (
                        <Icon className="w-4 h-4 text-slate-300" />
                      )}
                    </div>
                    <h3 className="text-xs font-bold text-white leading-snug">{layer.label}</h3>
                    <p className="text-[11px] text-slate-200/85 leading-relaxed">{layer.subtitle}</p>
                  </div>
                );
              })}
            </div>

            {/* Real-Time Discovered Facts Ticker (populated ONLY from real backend payload) */}
            {pendingTerminalJob?.result && (
              <div className="p-3.5 rounded-xl bg-white/5 border border-cyan-400/25 flex flex-wrap items-center gap-3 text-xs fx-reveal">
                <span className="px-2 py-0.5 rounded-full bg-cyan-500/20 text-cyan-200 text-[10px] font-semibold uppercase">
                  Found on Your Channel
                </span>
                <span className="text-slate-100">
                  Creator: <strong className="text-white">{pendingTerminalJob.result.profile.creator}</strong>
                </span>
                <span className="text-slate-100">
                  Subscribers: <strong className="text-cyan-300 font-mono">{fmtNum(pendingTerminalJob.result.performance.followersOrSubscribers)}</strong>
                </span>
                <span className="text-slate-100">
                  Videos Compared: <strong className="text-pink-300 font-mono">{pendingTerminalJob.result.contentItems.length}</strong>
                </span>
              </div>
            )}
          </div>
        )}

        {/* ============================================================
            GENERATED PERSONALIZED DASHBOARD (SAME UI)
            ============================================================ */}
        {machineState === 'COMPLETED' && job && result && (
          <div className="saas-card p-6 sm:p-8 space-y-6 shadow-2xl border-cyan-400/35 animate-fadeIn">
            {/* A. Profile Overview Header */}
            <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-5 pb-5 border-b border-white/15">
              <div className="flex items-start gap-4 min-w-0">
                {result.profile.thumbnailUrl ? (
                  /* eslint-disable-next-line @next/next/no-img-element */
                  <img
                    src={result.profile.thumbnailUrl}
                    alt=""
                    className="w-16 h-16 rounded-2xl object-cover border border-white/25 shrink-0"
                  />
                ) : (
                  <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-blue-600 to-violet-600 flex items-center justify-center shrink-0">
                    {result.profile.platform === 'YOUTUBE' ? (
                      <YouTubeIcon className="w-7 h-7 text-white" />
                    ) : (
                      <XIcon className="w-6 h-6 text-white" />
                    )}
                  </div>
                )}

                <div className="min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center gap-2 text-[11px]">
                    <span className="font-mono text-cyan-300">{result.profile.platform} &middot; {result.profile.contentType}</span>
                    <span
                      className={`px-2 py-0.5 rounded-full border font-medium ${result.profile.isDemo
                        ? 'bg-amber-400/20 border-amber-300/40 text-amber-200'
                        : result.profile.retrievalStatus === 'public_oembed'
                          ? 'bg-cyan-500/20 border-cyan-300/40 text-cyan-100'
                          : job.status === 'PARTIALLY_COMPLETED'
                            ? 'bg-orange-400/20 border-orange-300/40 text-orange-200'
                            : 'bg-emerald-500/20 border-emerald-400/40 text-emerald-200'
                        }`}
                    >
                      {result.profile.isDemo
                        ? 'Sample Preview'
                        : result.profile.retrievalStatus === 'public_oembed'
                          ? 'Public Post'
                          : job.status === 'PARTIALLY_COMPLETED'
                            ? 'Limited Access'
                            : 'Live Insights'}
                    </span>
                  </div>
                  <h3 className="text-lg sm:text-xl font-bold text-white line-clamp-2">
                    {result.profile.title || result.profile.creator}
                  </h3>
                  <div className="flex flex-wrap items-center gap-3 text-xs text-slate-300">
                    <span>{result.profile.creator}</span>
                    <a
                      href={result.profile.canonicalUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 text-cyan-300 hover:text-white"
                    >
                      <span>Source</span>
                      <ExternalLink className="w-3 h-3" />
                    </a>
                    <span className="font-mono text-[11px]">
                      Synced {new Date(result.profile.syncedAt).toLocaleTimeString()}
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={handleReset}
                  className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl hdr-glass hover:bg-white/15 text-white text-xs font-medium cursor-pointer"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  <span>Analyse Another Link</span>
                </button>
              </div>
            </div>

            {notice && (
              <div className="p-3 rounded-xl bg-cyan-500/15 border border-cyan-300/35 text-xs text-cyan-100 flex items-center justify-between">
                <span>{notice}</span>
                <button type="button" onClick={() => setNotice(null)} className="text-cyan-200 cursor-pointer">
                  <CloseIcon className="w-3.5 h-3.5" />
                </button>
              </div>
            )}

            {/* B. Performance / Content Readiness Overview Strip */}
            {result.profile.retrievalStatus === 'public_oembed' && result.profile.contentType === 'post' ? (
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
                {[
                  {
                    label: 'Copy Readiness',
                    value: result.contentAnalysis?.qualityScores?.overallScore != null
                      ? `${result.contentAnalysis.qualityScores.overallScore}/100`
                      : 'Scored',
                    sub: result.contentAnalysis?.qualityScores?.grade
                      ? `Grade ${result.contentAnalysis.qualityScores.grade} · Text Quality`
                      : 'Text Quality Score',
                    icon: Award,
                    color: 'text-amber-300',
                    glow: 'border-amber-300/35 bg-gradient-to-br from-amber-500/10 to-pink-500/10',
                  },
                  {
                    label: 'Post Length',
                    value: result.profile.wordCount != null ? `${result.profile.wordCount} words` : 'Loaded',
                    sub: result.contentAnalysis?.hookAnalysis?.rating === 'STRONG_CONTEXT' ? 'Strong opener length' : 'Quick read',
                    icon: FileText,
                    color: 'text-cyan-300',
                    glow: 'border-white/15 bg-white/5',
                  },
                  {
                    label: 'Tags & Mentions',
                    value: `${result.profile.hashtags?.length ?? 0} # · ${result.profile.mentions?.length ?? 0} @`,
                    sub: (result.profile.hashtags?.length ?? 0) === 0 ? 'Add 1–2 topic tags' : 'Tagged for discovery',
                    icon: Sparkles,
                    color: 'text-pink-300',
                    glow: 'border-white/15 bg-white/5',
                  },
                  {
                    label: 'Media & CTA',
                    value: result.profile.hasMedia ? 'Media Ready' : 'Text Only',
                    sub: result.contentAnalysis?.hasCta || result.contentAnalysis?.hasQuestion
                      ? 'Includes reply prompt'
                      : 'Missing reply prompt',
                    icon: MessageSquare,
                    color: 'text-violet-300',
                    glow: 'border-white/15 bg-white/5',
                  },
                ].map((kpi) => {
                  const Icon = kpi.icon;
                  return (
                    <div key={kpi.label} className={`p-4 rounded-xl border space-y-1 ${kpi.glow}`}>
                      <div className="flex items-center justify-between text-[11px] text-slate-300">
                        <span>{kpi.label}</span>
                        <Icon className={`w-4 h-4 ${kpi.color}`} />
                      </div>
                      <div className="text-lg sm:text-xl font-bold font-mono text-white">{kpi.value}</div>
                      <div className="text-[11px] text-slate-300/85">{kpi.sub}</div>
                    </div>
                  );
                })}
              </div>
            ) : (
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
                {[
                  { label: 'Followers / Subscribers', value: fmtNum(result.performance.followersOrSubscribers), icon: Users, color: 'text-cyan-300' },
                  { label: 'Views', value: fmtNum(result.performance.views), icon: Eye, color: 'text-blue-300' },
                  { label: 'Engagements', value: fmtNum(result.performance.engagements), icon: Heart, color: 'text-pink-300' },
                  { label: 'Engagement Rate', value: fmtNum(result.performance.engagementRate, '%'), icon: Percent, color: 'text-orange-300' },
                ].map((kpi) => {
                  const Icon = kpi.icon;
                  return (
                    <div key={kpi.label} className="p-4 rounded-xl bg-white/5 border border-white/15 space-y-1.5">
                      <div className="flex items-center justify-between text-[11px] text-slate-300">
                        <span>{kpi.label}</span>
                        <Icon className={`w-4 h-4 ${kpi.color}`} />
                      </div>
                      <div className="text-xl font-bold font-mono text-white">{kpi.value}</div>
                    </div>
                  );
                })}
              </div>
            )}

            {/* Dashboard Sub-Tabs (No technical Evidence tab) */}
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/15 pb-3">
              <div className="flex flex-wrap gap-2">
                {[
                  { id: 'overview', label: 'Summary' },
                  { id: 'content', label: `Your Content (${result.contentItems.length})` },
                  { id: 'diagnosis', label: `What We Noticed (${result.findings.length})` },
                  { id: 'recommendations', label: `Growth Ideas (${localRecommendations.length})` },
                  { id: 'experiments', label: `My Experiments (${createdExperiments.length})` },
                ].map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => setDashTab(t.id as typeof dashTab)}
                    className={`px-3.5 py-1.5 rounded-lg text-xs font-medium cursor-pointer transition-all ${dashTab === t.id
                      ? 'bg-gradient-to-r from-[#4F5BD5] via-[#962FBF] to-[#D62976] text-white shadow-md shadow-fuchsia-500/25'
                      : 'bg-white/5 text-slate-200 hover:text-white hover:bg-white/10'
                      }`}
                  >
                    {t.label}
                  </button>
                ))}
              </div>

              {localRecommendations.length > 0 && (
                <button
                  type="button"
                  onClick={() => {
                    setSpotlightIndex(0);
                    setSpotlightOpen(true);
                  }}
                  className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-full bg-gradient-to-r from-[#4F5BD5] via-[#D62976] to-[#FA7E1E] text-white text-xs font-semibold shadow-[0_0_20px_rgba(214,41,118,0.45)] hover:brightness-110 transition-all cursor-pointer"
                >
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Top Growth Tip</span>
                </button>
              )}
            </div>

            {dashTab === 'overview' && (
              <div className="space-y-4 fx-reveal">
                {/* Real Retrieved X Post Preview Card */}
                {result.profile.platform === 'X' && result.profile.description && (
                  <div className="p-5 rounded-2xl bg-white/[0.06] border border-cyan-300/25 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                      <div className="inline-flex items-center gap-2 font-semibold text-white">
                        <XIcon className="w-4 h-4 text-cyan-300" />
                        <span>{result.profile.creator}</span>
                      </div>
                      <div className="flex items-center gap-2 text-[11px] text-slate-300">
                        {result.profile.hasMedia && (
                          <span className="px-2 py-0.5 rounded-full bg-violet-500/20 border border-violet-300/35 text-violet-200">
                            Media Attached
                          </span>
                        )}
                        {result.profile.publishedAt && <span>{result.profile.publishedAt}</span>}
                      </div>
                    </div>
                    <p className="text-sm sm:text-[15px] text-white leading-relaxed whitespace-pre-line">
                      {result.profile.description}
                    </p>
                    {((result.profile.hashtags && result.profile.hashtags.length > 0) ||
                      (result.profile.mentions && result.profile.mentions.length > 0)) && (
                        <div className="flex flex-wrap gap-2 pt-1">
                          {result.profile.hashtags?.map((tag) => (
                            <span key={tag} className="px-2.5 py-0.5 rounded-full bg-pink-500/15 border border-pink-300/30 text-[11px] text-pink-200 font-medium">
                              {tag}
                            </span>
                          ))}
                          {result.profile.mentions?.map((m) => (
                            <span key={m} className="px-2.5 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-300/30 text-[11px] text-cyan-200 font-medium">
                              {m}
                            </span>
                          ))}
                        </div>
                      )}
                  </div>
                )}

                {/* Warm, Plain-English AI Summary */}
                {result.aiIntelligence?.executiveSummary && (
                  <div className="relative p-[1.5px] rounded-2xl bg-gradient-to-r from-cyan-400/70 via-purple-500/70 to-orange-400/70 shadow-[0_0_28px_rgba(150,47,191,0.22)]">
                    <div
                      className={`p-5 sm:p-6 rounded-[15px] space-y-3 ${
                        embedded ? 'bg-white/95 text-[#0f172a]' : 'bg-[#0b1538]/95'
                      }`}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                        <span
                          className={`font-bold inline-flex items-center gap-1.5 text-sm ${
                            embedded
                              ? 'dash-rainbow-text'
                              : 'text-transparent bg-clip-text bg-gradient-to-r from-cyan-200 via-pink-200 to-amber-200'
                          }`}
                        >
                          <Sparkles className={`w-4 h-4 ${embedded ? 'text-pink-500' : 'text-pink-300'}`} />
                          <span>Your Growth Takeaway</span>
                        </span>
                        {localRecommendations.length > 0 && (
                          <button
                            type="button"
                            onClick={() => {
                              setSpotlightIndex(0);
                              setSpotlightOpen(true);
                            }}
                            className={`text-[11px] font-semibold inline-flex items-center gap-1 cursor-pointer ${
                              embedded ? 'text-indigo-700 hover:text-pink-600' : 'text-amber-200 hover:text-white'
                            }`}
                          >
                            <span>See top glowing tip</span>
                            <ArrowRight className="w-3 h-3" />
                          </button>
                        )}
                      </div>
                      <p className={`text-sm sm:text-[15px] leading-relaxed ${embedded ? 'text-[#0f172a]' : 'text-white/95'}`}>
                        {cleanHumanText(result.aiIntelligence.executiveSummary)}
                      </p>
                    </div>
                  </div>
                )}

                {/* Visual Copy Scorecard Chart + Progress Breakdown (X POST_CONTENT_ANALYSIS) */}
                {result.profile.platform === 'X' && result.contentAnalysis?.qualityScores?.breakdown && (
                  <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
                    <div className="lg:col-span-5 p-5 rounded-2xl bg-white/[0.05] border border-white/15 space-y-3.5">
                      <div className="flex items-center justify-between">
                        <div>
                          <div className="text-xs font-bold text-white">Copy Strength Scorecard</div>
                          <div className="text-[11px] text-slate-300">Writing check · Grade {result.contentAnalysis.qualityScores.grade}</div>
                        </div>
                        <span className="px-3 py-1 rounded-full bg-gradient-to-r from-[#4F5BD5] via-[#962FBF] to-[#D62976] text-white font-mono text-sm font-extrabold">
                          {result.contentAnalysis.qualityScores.overallScore}/100
                        </span>
                      </div>
                      <div className="space-y-3">
                        {result.contentAnalysis.qualityScores.breakdown.map((b) => (
                          <div key={b.dimension} className="space-y-1">
                            <div className="flex items-center justify-between text-xs">
                              <span className="font-semibold text-white">{b.dimension}</span>
                              <span className="font-mono text-slate-200">{b.score}/100</span>
                            </div>
                            <div className="h-2 w-full rounded-full bg-white/10 overflow-hidden">
                              <div
                                className="h-full rounded-full transition-all duration-500"
                                style={{ width: `${b.score}%`, backgroundColor: b.color }}
                              />
                            </div>
                            <div className="text-[11px] text-slate-300">{b.tip}</div>
                          </div>
                        ))}
                      </div>
                    </div>

                    <div className="lg:col-span-7 p-5 rounded-2xl bg-white/[0.05] border border-white/15 flex flex-col justify-between gap-2">
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-white">Post Structure Breakdown</span>
                        <span className="text-[10px] text-slate-400">Based on your wording</span>
                      </div>
                      <div className="h-52 w-full">
                        <ResponsiveContainer width="100%" height="100%">
                          <BarChart data={result.contentAnalysis.qualityScores.breakdown} margin={{ top: 10, right: 12, left: -18, bottom: 0 }}>
                            <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.09)" vertical={false} />
                            <XAxis dataKey="dimension" stroke="#cbd5e1" fontSize={11} tickLine={false} />
                            <YAxis domain={[0, 100]} stroke="#cbd5e1" fontSize={10} tickLine={false} axisLine={false} />
                            <Tooltip
                              contentStyle={{
                                backgroundColor: '#0e1a3d',
                                borderColor: 'rgba(139,92,246,0.45)',
                                borderRadius: '10px',
                                fontSize: '11px',
                                color: '#fff',
                              }}
                              formatter={(value) => [`${String(value ?? 0)} / 100`, 'Score']}
                            />
                            <Bar dataKey="score" radius={[8, 8, 0, 0]}>
                              {result.contentAnalysis.qualityScores.breakdown.map((entry, idx) => (
                                <Cell key={`cell-${idx}`} fill={entry.color} />
                              ))}
                            </Bar>
                          </BarChart>
                        </ResponsiveContainer>
                      </div>
                    </div>
                  </div>
                )}

                {/* Ready-to-Post AI Rewrites (with one-click Copy!) */}
                {result.profile.platform === 'X' && result.contentAnalysis?.suggestedRewrites && result.contentAnalysis.suggestedRewrites.length > 0 && (
                  <div className="space-y-3">
                    <div className="flex items-center justify-between">
                      <h4 className="text-sm font-bold text-white flex items-center gap-2">
                        <Sparkles className="w-4 h-4 text-amber-300" />
                        <span>Ready-to-Post Rewrites</span>
                      </h4>
                      <span className="text-[11px] text-slate-300">Tailored to your exact post</span>
                    </div>
                    <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                      {result.contentAnalysis.suggestedRewrites.map((rw, idx) => (
                        <div key={idx} className="p-4 rounded-2xl bg-gradient-to-br from-white/[0.07] to-white/[0.03] border border-white/15 flex flex-col justify-between gap-3 fx-glow-card-hover">
                          <div className="space-y-2">
                            <div className="flex items-center justify-between gap-2">
                              <span className="text-[11px] font-bold text-cyan-200">{rw.label}</span>
                              <button
                                type="button"
                                onClick={() => {
                                  navigator.clipboard?.writeText(rw.text).catch(() => { });
                                  setCopiedRewriteIdx(idx);
                                  setNotice(`Copied "${rw.label}" to clipboard!`);
                                  window.setTimeout(() => setCopiedRewriteIdx((cur) => (cur === idx ? null : cur)), 2000);
                                }}
                                className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-white/10 hover:bg-white/20 text-[10px] font-semibold text-white cursor-pointer transition-colors"
                              >
                                {copiedRewriteIdx === idx ? (
                                  <>
                                    <Check className="w-3 h-3 text-emerald-300" />
                                    <span>Copied</span>
                                  </>
                                ) : (
                                  <>
                                    <Copy className="w-3 h-3" />
                                    <span>Copy</span>
                                  </>
                                )}
                              </button>
                            </div>
                            <p className="text-xs text-white/95 leading-relaxed whitespace-pre-line">{rw.text}</p>
                          </div>
                          <div className="text-[10px] text-pink-200/90 font-medium pt-2 border-t border-white/10">
                            {rw.goal}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                {result.profile.platform === 'X' && result.contentAnalysis && result.analysisType === 'POST_CONTENT_ANALYSIS' && (
                  <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3 text-xs">
                    {[
                      { label: 'Hook Assessment', value: result.contentAnalysis.hookAnalysis?.summary, color: 'text-cyan-200' },
                      { label: 'Message Clarity', value: result.contentAnalysis.messageClarity?.summary, color: 'text-indigo-200' },
                      { label: 'Audience Prompt', value: result.contentAnalysis.audiencePrompt?.summary, color: 'text-purple-200' },
                      { label: 'CTA Check', value: result.contentAnalysis.ctaAnalysis?.summary, color: 'text-pink-200' },
                      { label: 'Hashtags & Mentions', value: `${result.contentAnalysis.hashtagAnalysis?.summary || ''} ${result.contentAnalysis.mentionAnalysis?.summary || ''}`.trim(), color: 'text-orange-200' },
                      { label: 'Structure & Media', value: `${result.contentAnalysis.contentStructure?.summary || ''} ${result.contentAnalysis.mediaMetadata?.summary || ''}`.trim(), color: 'text-amber-200' },
                    ].map((card) => (
                      <div key={card.label} className="p-4 rounded-xl bg-white/[0.04] border border-white/15 space-y-1.5">
                        <div className={`text-[11px] font-bold uppercase tracking-wider ${card.color}`}>
                          {card.label}
                        </div>
                        <p className="text-slate-200 leading-relaxed">{card.value}</p>
                      </div>
                    ))}
                  </div>
                )}

                {result.profile.platform === 'X' && result.contentAnalysis && result.analysisType === 'PROFILE_IDENTIFICATION' && (
                  <div className="p-5 rounded-2xl bg-white/[0.05] border border-cyan-300/25 space-y-2 text-xs">
                    <div className="font-bold text-cyan-200">Profile Identification Only</div>
                    <p className="text-slate-200 leading-relaxed">
                      {result.contentAnalysis.note || 'Paste an individual X post link to unlock full content intelligence analysis.'}
                    </p>
                  </div>
                )}

                {/* Show live X numeric counters ONLY when real API numbers actually arrived */}
                {result.profile.platform === 'X' && result.performanceMetrics?.available && (
                  <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8 gap-2.5 text-[11px]">
                    {[
                      { label: 'Followers', value: result.performance.followersOrSubscribers },
                      { label: 'Following', value: result.performance.following },
                      { label: 'Posts', value: result.performance.postCount },
                      { label: 'Impressions', value: result.performance.impressions },
                      { label: 'Likes', value: result.performance.likes },
                      { label: 'Replies', value: result.performance.replies },
                      { label: 'Reposts', value: result.performance.reposts },
                      { label: 'Video Views', value: result.performance.videoViews },
                    ].map((m) => (
                      <div key={m.label} className="p-2.5 rounded-xl bg-white/[0.04] border border-white/10 space-y-0.5">
                        <div className="text-slate-400">{m.label}</div>
                        <div className="font-mono font-semibold text-white">
                          {m.value != null ? Number(m.value).toLocaleString() : '—'}
                        </div>
                      </div>
                    ))}
                  </div>
                )}

                {/* Clean Data Included Footer (no internal billing or API text) */}
                {result.dataCoverage && (
                  <div className="px-4 py-3 rounded-xl bg-white/[0.04] border border-white/12 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-200">
                    <span>
                      <strong className="text-emerald-300">Included:</strong> {(result.dataCoverage.retrieved || []).join(' · ')}
                    </span>
                    <span className="text-slate-400">
                      Built strictly from publicly visible post details.
                    </span>
                  </div>
                )}

                {result.performance.engagementFormula && result.retrievalMode !== 'PUBLIC_METADATA' && (
                  <div className="p-3.5 rounded-xl bg-white/5 border border-white/15 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-200">
                    <span>
                      <strong className="text-cyan-300">How we measured engagement:</strong> {cleanHumanText(result.performance.engagementFormula)}
                    </span>
                    {result.performance.medianViews != null && (
                      <span className="font-mono text-pink-200">
                        Typical Video Views: {fmtNum(result.performance.medianViews)}
                      </span>
                    )}
                  </div>
                )}

                {/* Sentiment Strip (ONLY when real audience comments were actually retrieved) */}
                {result.retrievalMode !== 'PUBLIC_METADATA' && result.sentiment && (result.sentiment.sample_size || 0) > 0 && (
                  <div className="p-4 rounded-xl bg-white/5 border border-white/15 space-y-2">
                    <div className="flex items-center justify-between text-xs">
                      <span className="font-semibold text-white">
                        Audience Comment Sentiment ({result.sentiment.sample_size} analyzed comments)
                      </span>
                      <span className="font-mono text-[11px] text-slate-200">
                        +{result.sentiment.positive ?? 0}% / {result.sentiment.neutral ?? 0}% / -{result.sentiment.negative ?? 0}%
                      </span>
                    </div>
                    <div className="h-2.5 w-full rounded-full overflow-hidden flex bg-white/10">
                      <div style={{ width: `${result.sentiment.positive ?? 0}%` }} className="bg-emerald-400" />
                      <div style={{ width: `${result.sentiment.neutral ?? 0}%` }} className="bg-slate-400" />
                      <div style={{ width: `${result.sentiment.negative ?? 0}%` }} className="bg-rose-400" />
                    </div>
                  </div>
                )}

                {result.contentItems.length > 1 && (
                  <div className="h-64 w-full p-4 rounded-xl bg-white/5 border border-white/15 space-y-2">
                    <div className="text-xs font-semibold text-white">
                      Video Performance vs Creator&apos;s Recent Uploads
                    </div>
                    <ResponsiveContainer width="100%" height="90%">
                      <BarChart
                        data={result.contentItems.slice(0, 8).map((c, idx) => ({
                          name: (c.title || `Item ${idx + 1}`).slice(0, 14),
                          views: typeof c.views === 'number' ? c.views : 0,
                        }))}
                      >
                        <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.1)" vertical={false} />
                        <XAxis dataKey="name" stroke="#cbd5e1" fontSize={10} />
                        <YAxis stroke="#cbd5e1" fontSize={10} tickFormatter={(v) => (v >= 1000 ? `${Math.round(v / 1000)}k` : String(v))} />
                        <Tooltip contentStyle={{ backgroundColor: '#0e1a3d', borderColor: 'rgba(56,189,248,0.35)', borderRadius: '10px', fontSize: '11px', color: '#fff' }} />
                        <Bar dataKey="views" fill="#38BDF8" radius={[6, 6, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                )}
                {result.retrievalMode !== 'PUBLIC_METADATA' && result.warnings && result.warnings.length > 0 && (
                  <div className="p-4 rounded-xl bg-amber-500/10 border border-amber-300/30 text-xs text-amber-100 space-y-1">
                    <div className="font-semibold">Helpful Notes</div>
                    {result.warnings.map((w, i) => (
                      <div key={i}>&bull; {cleanHumanText(w)}</div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {dashTab === 'content' && (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                {result.contentItems.map((item, idx) => (
                  <div key={item.content_id || idx} className="p-4 rounded-xl bg-white/5 border border-white/15 flex gap-3.5">
                    {item.thumbnail_url && (
                      /* eslint-disable-next-line @next/next/no-img-element */
                      <img src={item.thumbnail_url} alt="" className="w-20 h-14 rounded-lg object-cover shrink-0 border border-white/15" />
                    )}
                    <div className="min-w-0 flex-1 space-y-1.5">
                      <div className="text-xs font-semibold text-white line-clamp-2">{item.title || 'Untitled'}</div>
                      <div className="flex flex-wrap gap-3 text-[11px] font-mono text-slate-300">
                        <span>Views: {fmtNum(item.views)}</span>
                        <span>Likes: {fmtNum(item.likes)}</span>
                        <span className="inline-flex items-center gap-1">
                          <MessageSquare className="w-3 h-3" /> {fmtNum(item.comments)}
                        </span>
                        <span className="text-cyan-300">ER: {fmtNum(item.engagement_rate, '%')}</span>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {dashTab === 'diagnosis' && (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {result.findings.map((f) => (
                  <div key={f.id} className="p-5 rounded-2xl bg-white/5 border border-white/15 space-y-3 text-xs fx-glow-card-hover">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-semibold text-cyan-200">
                        {humanCategoryLabel(f.problemCategory)}
                      </span>
                      <span className={`px-2.5 py-0.5 rounded-full border text-[10px] font-semibold ${statusPillClass(f.status)}`}>
                        {humanStatusLabel(f.status)}
                      </span>
                    </div>
                    <h4 className="font-bold text-white text-sm leading-snug">{cleanHumanText(f.title)}</h4>
                    <p className="text-slate-200 leading-relaxed">{cleanHumanText(f.symptom)}</p>
                    {f.possibleExplanations.length > 0 && (
                      <div className="p-3 rounded-xl bg-white/5 text-[11px] text-slate-200 space-y-1.5">
                        <strong className="text-violet-200 block">Why this might be happening:</strong>
                        {f.possibleExplanations.map((ex, i) => (
                          <div key={i}>&bull; {cleanHumanText(ex)}</div>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}

            {dashTab === 'recommendations' && (
              <div className="space-y-3.5">
                <div className="flex flex-wrap items-center justify-between gap-2 p-3.5 rounded-xl bg-gradient-to-r from-[#4F5BD5]/15 via-[#962FBF]/15 to-[#FA7E1E]/15 border border-pink-400/25 text-xs">
                  <span className="text-slate-100">
                    Click any idea below to open it in the <strong className="text-amber-200">Glowing Spotlight</strong> with step-by-step guidance.
                  </span>
                  {localRecommendations.length > 0 && (
                    <button
                      type="button"
                      onClick={() => {
                        setSpotlightIndex(0);
                        setSpotlightOpen(true);
                      }}
                      className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/10 hover:bg-white/20 text-white font-semibold cursor-pointer"
                    >
                      <Sparkles className="w-3.5 h-3.5 text-amber-300" />
                      <span>Launch Spotlight</span>
                    </button>
                  )}
                </div>

                {localRecommendations.map((rec, idx) => {
                  const priority = humanPriorityBadge(rec.priorityScore);
                  return (
                    <div
                      key={rec.id}
                      onClick={() => {
                        setSpotlightIndex(idx);
                        setSpotlightOpen(true);
                      }}
                      className="p-5 rounded-2xl bg-white/5 border border-white/15 space-y-3 text-xs fx-glow-card-hover cursor-pointer"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className={`px-2.5 py-0.5 rounded-full border text-[11px] font-semibold ${priority.style}`}>
                            {priority.label}
                          </span>
                          <span className="text-[11px] text-slate-300">
                            {humanCategoryLabel(rec.problemCategory)}
                          </span>
                        </div>
                        <div className="flex flex-wrap gap-2" onClick={(e) => e.stopPropagation()}>
                          <button
                            type="button"
                            onClick={() => handleDecision(rec.id, 'ACCEPTED')}
                            className="px-3 py-1 rounded-lg bg-emerald-500/20 border border-emerald-400/35 text-emerald-200 hover:bg-emerald-500/30 font-medium cursor-pointer"
                          >
                            Save Plan
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDecision(rec.id, 'REJECTED')}
                            className="px-3 py-1 rounded-lg bg-rose-500/20 border border-rose-400/35 text-rose-200 hover:bg-rose-500/30 font-medium cursor-pointer"
                          >
                            Dismiss
                          </button>
                          <button
                            type="button"
                            onClick={() => handleCreateExperiment(rec)}
                            className="px-3 py-1 rounded-lg bg-gradient-to-r from-[#4F5BD5]/60 to-[#962FBF]/60 border border-cyan-300/40 text-white inline-flex items-center gap-1 hover:brightness-110 font-medium cursor-pointer"
                          >
                            <FlaskConical className="w-3 h-3" />
                            <span>Try Experiment</span>
                          </button>
                        </div>
                      </div>
                      <h4 className="font-bold text-white text-sm sm:text-base leading-snug">
                        {cleanHumanText(rec.identifiedOpportunity || rec.title || rec.action)}
                      </h4>
                      <p className="text-slate-200 leading-relaxed">
                        <strong className="text-cyan-200 font-medium">Observation:</strong> {cleanHumanText(rec.supportingObservation || rec.supportingContentEvidence || rec.whyTest)}
                      </p>
                      {(rec.proposedChange || rec.exactAction || rec.howToImplement) && (
                        <p className="text-slate-300 leading-relaxed">
                          <strong className="text-pink-200 font-medium">Suggested change:</strong> {cleanHumanText(rec.proposedChange || rec.exactAction || rec.howToImplement)}
                        </p>
                      )}
                      {rec.limitations && (
                        <p className="text-[11px] text-amber-200/90">
                          Good to know: {cleanHumanText(rec.limitations)}
                        </p>
                      )}
                      <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-300 pt-2 border-t border-white/10">
                        <span>
                          Status: <strong className="text-white">{humanStatusLabel(rec.status)}</strong> &middot; Watch: <strong className="text-cyan-200">{humanMetricLabel(rec.expectedMetricToObserve || rec.primaryMetric)}</strong> over {cleanHumanText(rec.evaluationWindow) || '2 weeks'}
                        </span>
                        <span className="text-pink-300 font-semibold inline-flex items-center gap-1">
                          <Sparkles className="w-3 h-3" /> Open tip
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {dashTab === 'experiments' && (
              <div className="space-y-3 text-xs">
                {createdExperiments.length > 0 ? (
                  createdExperiments.map((exp) => (
                    <div key={exp.id} className="p-4 rounded-xl bg-white/5 border border-white/15 space-y-1.5">
                      <div className="text-[11px] font-semibold text-cyan-300">
                        {humanStatusLabel(exp.status)} &middot; {exp.platform === 'YOUTUBE' ? 'YouTube' : 'X'}
                      </div>
                      <div className="font-semibold text-white text-sm">{cleanHumanText(exp.proposed_action)}</div>
                      <div className="text-slate-300">
                        Starting point: {fmtNum(exp.baseline_value)} ({humanMetricLabel(exp.baseline_metric)}) &middot; Check again in {exp.measurement_window_days} days
                      </div>
                    </div>
                  ))
                ) : (
                  <div className="p-8 text-center text-slate-300 flex flex-col items-center gap-2">
                    <RefreshCw className="w-5 h-5 text-cyan-300" />
                    <span>Open &ldquo;Growth Ideas&rdquo; and click &ldquo;Try Experiment&rdquo; on any tip to track how it performs.</span>
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </div>

      {/* ============================================================
          SPECIAL GLOWING RECOMMENDATION SPOTLIGHT POP-UP MODAL
          ============================================================ */}
      {spotlightOpen && localRecommendations[spotlightIndex] && (() => {
        const activeRec = localRecommendations[spotlightIndex];
        const priority = humanPriorityBadge(activeRec.priorityScore);
        return (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center p-4 sm:p-6 bg-[#050a1e]/75 backdrop-blur-md"
            role="dialog"
            aria-modal="true"
            aria-label="Top growth recommendation spotlight"
            onClick={() => setSpotlightOpen(false)}
          >
            {/* Ambient floating blooms */}
            <div className="pointer-events-none absolute w-72 h-72 rounded-full bg-[#4F5BD5]/35 blur-3xl -translate-x-28 -translate-y-20" />
            <div className="pointer-events-none absolute w-72 h-72 rounded-full bg-[#D62976]/30 blur-3xl translate-x-28 translate-y-20" />
            <div className="pointer-events-none absolute w-56 h-56 rounded-full bg-[#FA7E1E]/25 blur-3xl translate-y-32" />

            <div
              className="relative w-full max-w-xl fx-glow-popup"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Floating sparkles */}
              <Sparkles className="hidden sm:block w-6 h-6 text-[#FEDA75] absolute -top-5 -left-4 fx-sparkle-float pointer-events-none drop-shadow-[0_0_12px_rgba(254,218,117,0.9)]" />
              <Sparkles className="hidden sm:block w-5 h-5 text-cyan-300 absolute -bottom-4 -right-3 fx-sparkle-float-delay pointer-events-none drop-shadow-[0_0_12px_rgba(56,189,248,0.9)]" />

              <div className="fx-glow-frame">
                <div className="relative rounded-[1.6rem] bg-gradient-to-br from-[#0e1940] via-[#17123d] to-[#1e1036] p-6 sm:p-8 space-y-5 overflow-hidden">
                  {/* Soft inner shimmer corner */}
                  <div className="absolute -top-20 -right-20 w-52 h-52 rounded-full bg-gradient-to-br from-[#FEDA75]/20 via-[#D62976]/20 to-transparent blur-2xl pointer-events-none" />

                  {/* Top Row */}
                  <div className="flex items-start justify-between gap-3 relative">
                    <div className="space-y-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full border text-[11px] font-bold ${priority.style}`}>
                          <Sparkles className="w-3.5 h-3.5" />
                          <span>{priority.label}</span>
                        </span>
                        <span className="text-[11px] font-medium text-slate-300">
                          Tip {spotlightIndex + 1} of {localRecommendations.length}
                        </span>
                      </div>
                      <h3 className="text-xl sm:text-2xl font-extrabold text-transparent bg-clip-text bg-gradient-to-r from-white via-[#FEDA75] to-pink-200 leading-tight">
                        {cleanHumanText(activeRec.action)}
                      </h3>
                    </div>

                    <button
                      type="button"
                      onClick={() => setSpotlightOpen(false)}
                      aria-label="Close growth tip popup"
                      className="p-2 rounded-xl bg-white/10 hover:bg-white/20 text-white cursor-pointer shrink-0 transition-colors"
                    >
                      <CloseIcon className="w-4 h-4" />
                    </button>
                  </div>

                  {/* Three Simple Human Sections */}
                  <div className="space-y-3 text-xs sm:text-sm relative">
                    <div className="p-4 rounded-2xl bg-white/[0.06] border border-white/15 space-y-1">
                      <div className="text-[11px] font-bold uppercase tracking-wider text-cyan-300">
                        Why this matters for you
                      </div>
                      <p className="text-slate-100 leading-relaxed">
                        {cleanHumanText(activeRec.whyTest)}
                      </p>
                    </div>

                    <div className="p-4 rounded-2xl bg-white/[0.06] border border-white/15 space-y-1">
                      <div className="text-[11px] font-bold uppercase tracking-wider text-pink-300">
                        How to try it today
                      </div>
                      <p className="text-slate-100 leading-relaxed">
                        {cleanHumanText(activeRec.howToImplement)}
                      </p>
                    </div>

                    <div className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 rounded-xl bg-gradient-to-r from-cyan-500/10 to-orange-400/10 border border-white/10 text-xs">
                      <span className="text-slate-200">
                        What to watch: <strong className="text-white">{humanMetricLabel(activeRec.primaryMetric)}</strong>
                      </span>
                      <span className="text-amber-200 font-semibold">
                        Check after {cleanHumanText(activeRec.evaluationWindow) || '2 weeks'}
                      </span>
                    </div>
                  </div>

                  {/* Action Buttons */}
                  <div className="flex flex-wrap items-center justify-between gap-3 pt-2 relative">
                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleDecision(activeRec.id, 'ACCEPTED')}
                        className="px-4 py-2.5 rounded-xl bg-gradient-to-r from-[#4F5BD5] via-[#962FBF] to-[#D62976] hover:brightness-110 text-white text-xs font-bold shadow-[0_0_24px_rgba(214,41,118,0.45)] cursor-pointer transition-all"
                      >
                        {activeRec.status === 'ACCEPTED' ? 'Saved ✓' : 'Save This Plan'}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleCreateExperiment(activeRec)}
                        className="px-4 py-2.5 rounded-xl bg-white/10 hover:bg-white/20 border border-white/20 text-white text-xs font-semibold inline-flex items-center gap-1.5 cursor-pointer transition-colors"
                      >
                        <FlaskConical className="w-3.5 h-3.5 text-cyan-300" />
                        <span>Try as Experiment</span>
                      </button>
                    </div>

                    {localRecommendations.length > 1 && (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            setSpotlightIndex((prev) =>
                              (prev - 1 + localRecommendations.length) % localRecommendations.length
                            )
                          }
                          className="px-3 py-2 rounded-xl bg-white/10 hover:bg-white/20 text-white text-xs font-medium cursor-pointer"
                        >
                          Prev
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            setSpotlightIndex((prev) => (prev + 1) % localRecommendations.length)
                          }
                          className="px-3 py-2 rounded-xl bg-gradient-to-r from-[#FA7E1E] to-[#D62976] hover:brightness-110 text-white text-xs font-semibold inline-flex items-center gap-1 cursor-pointer"
                        >
                          <span>Next Tip</span>
                          <ArrowRight className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            </div>
          </div>
        );
      })()}
    </section>
  );
}
