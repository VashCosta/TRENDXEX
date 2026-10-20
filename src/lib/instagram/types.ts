export interface MetaOAuthState {
  userId: string;
  nonce: string;
  timestamp: number;
}

export interface MetaPageItem {
  id: string;
  name: string;
  access_token: string;
  instagram_business_account?: {
    id: string;
    username?: string;
    name?: string;
    profile_picture_url?: string;
    followers_count?: number;
  };
}

export interface InstagramMediaItem {
  id: string;
  caption?: string;
  media_type: 'IMAGE' | 'VIDEO' | 'CAROUSEL_ALBUM';
  media_product_type?: string; // 'REELS' | 'FEED'
  media_url?: string;
  thumbnail_url?: string;
  permalink?: string;
  timestamp: string;
  like_count?: number;
  comments_count?: number;
}

export interface InstagramMetricInsight {
  name: string;
  period: string;
  values: { value: number }[];
}

export interface SyncResult {
  success: boolean;
  postsSynced: number;
  metricsSynced: number;
  message: string;
  syncedAt: string;
  mode: 'live' | 'demo';
  error?: string;
}
