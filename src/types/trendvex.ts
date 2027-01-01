export type Platform = 'youtube' | 'instagram' | 'x';

export type ContentType = 'video' | 'short' | 'channel' | 'post' | 'reel' | 'profile';

export type RetrievalStatus = 
  | 'live_success' 
  | 'public_oembed'
  | 'permission_required' 
  | 'missing_credentials' 
  | 'api_failure' 
  | 'demo' 
  | 'not_found'
  | 'rate_limited';

export interface MetricsData {
  views?: number | null;
  likes?: number | null;
  comments?: number | null;
  shares?: number | null;
  reposts?: number | null;
  subscribers?: number | null;
  video_count?: number | null;
  engagement_rate?: number | null;
  engagement_formula?: string;
  duration_seconds?: number | null;
  word_count?: number | null;
  hashtag_count?: number | null;
  mention_count?: number | null;
}

export interface SentimentBreakdown {
  positive: number;
  neutral: number;
  negative: number;
  sample_size: number;
  caption_sentiment?: string;
  comments_sentiment?: string;
  sampling_limitations: string;
  themes: string[];
}

export interface ContentIntelligence {
  keywords: { word: string; count: number }[];
  hashtags: { tag: string; count: number }[];
  topics: string[];
  caption_readability: {
    reading_ease_score: number;
    reading_level: string;
    avg_sentence_length: number;
    word_count: number;
  };
  hook_clarity: {
    clarity_rating: string;
    has_question: boolean;
    opening_length_chars: number;
    hook_text: string;
  };
  cta_presence: {
    has_cta: boolean;
    detected_types: string[];
    summary: string;
  };
  themes: string[];
}

export interface RecommendationItem {
  action: string;
  evidence: string;
  goal: string;
  confidence: 'high' | 'medium' | 'low';
  limitations?: string;
}

export interface DataTransparency {
  data_source: string;
  retrieved_fields: string[];
  missing_fields: string[];
  authorization_status: string;
  timestamp: string;
  processing_limitations: string[];
}

export interface AnalysisRecord {
  id: string;
  submitted_url: string;
  normalized_url: string;
  platform: Platform;
  content_type: ContentType;
  content_id?: string | null;
  title?: string | null;
  creator?: string | null;
  author_url?: string | null;
  published_at?: string | null;
  thumbnail_url?: string | null;
  permalink?: string | null;
  retrieval_status: RetrievalStatus;
  is_demo: boolean;
  metrics: MetricsData;
  sentiment: SentimentBreakdown;
  content_intelligence: ContentIntelligence;
  recommendations: RecommendationItem[];
  transparency: DataTransparency;
  created_at: string;
}

export interface PlatformStatus {
  platform: Platform;
  display_name: string;
  configured: boolean;
  supported_content_types: string[];
  status_message: string;
  required_permissions: string;
}

export interface UrlDetectionResult {
  is_valid: boolean;
  platform?: Platform | null;
  content_type?: ContentType | null;
  content_id?: string | null;
  normalized_url?: string | null;
  error?: string | null;
}
