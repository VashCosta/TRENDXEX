'use client';

import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';

export interface AuthUser {
  id: string;
  full_name: string;
  email: string;
  avatar_url: string | null;
  auth_provider: string;
  email_verified: boolean;
  role?: string;
  is_admin?: boolean;
  has_password: boolean;
  deletion_requested_at: string | null;
  created_at: string | null;
}

export interface AuthConfig {
  google_oauth_configured: boolean;
  email_delivery_enabled: boolean;
  email_delivery_configured: boolean;
  require_email_otp: boolean;
  enquiry_receiver_email: string;
  otp_expiry_minutes: number;
  otp_resend_cooldown_seconds: number;
}

export type AuthModalView =
  | 'welcome'
  | 'signup'
  | 'verify-otp'
  | 'login'
  | 'login-otp'
  | 'forgot-password'
  | 'reset-password';

interface AuthContextValue {
  user: AuthUser | null;
  authConfig: AuthConfig;
  loading: boolean;
  modalOpen: boolean;
  modalView: AuthModalView;
  modalBanner: string | null;
  openAuthModal: (view?: AuthModalView, onAfterAuth?: () => void, banner?: string) => void;
  closeAuthModal: () => void;
  setModalView: (view: AuthModalView) => void;
  setModalBanner: (msg: string | null) => void;
  refreshAuth: () => Promise<AuthUser | null>;
  completeAuth: (user: AuthUser) => boolean;
  logout: () => Promise<void>;
}

const DEFAULT_CONFIG: AuthConfig = {
  google_oauth_configured: false,
  email_delivery_enabled: true,
  email_delivery_configured: false,
  require_email_otp: false,
  enquiry_receiver_email: 'vashcosta1@gmail.com',
  otp_expiry_minutes: 5,
  otp_resend_cooldown_seconds: 60,
};

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [authConfig, setAuthConfig] = useState<AuthConfig>(DEFAULT_CONFIG);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [modalView, setModalView] = useState<AuthModalView>('welcome');
  const [modalBanner, setModalBanner] = useState<string | null>(null);
  const [pendingAction, setPendingAction] = useState<(() => void) | null>(null);

  const refreshAuth = useCallback(async (): Promise<AuthUser | null> => {
    try {
      const [cfgRes, meRes] = await Promise.all([
        fetch('/api/auth/config', { cache: 'no-store', signal: AbortSignal.timeout(8000) }),
        fetch('/api/auth/me', { cache: 'no-store', signal: AbortSignal.timeout(8000) }),
      ]);
      if (cfgRes.ok) {
        const cfg = await cfgRes.json();
        setAuthConfig({
          google_oauth_configured: Boolean(cfg.google_oauth_configured),
          email_delivery_enabled: cfg.email_delivery_enabled !== false,
          email_delivery_configured: Boolean(cfg.email_delivery_configured),
          require_email_otp: Boolean(cfg.require_email_otp),
          enquiry_receiver_email: String(cfg.enquiry_receiver_email || 'vashcosta1@gmail.com'),
          otp_expiry_minutes: Number(cfg.otp_expiry_minutes || 5),
          otp_resend_cooldown_seconds: Number(cfg.otp_resend_cooldown_seconds || 60),
        });
      }
      if (meRes.ok) {
        const me = await meRes.json();
        if (me?.authenticated && me?.user) {
          setUser(me.user);
          return me.user as AuthUser;
        }
      }
      setUser(null);
      return null;
    } catch {
      setUser(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void refreshAuth();
    // Surface OAuth callback errors cleanly in the modal
    if (typeof window !== 'undefined') {
      const params = new URLSearchParams(window.location.search);
      const authError = params.get('auth_error');
      if (authError) {
        setModalView('login');
        setModalBanner(authError);
        setModalOpen(true);
        params.delete('auth_error');
        const nextUrl = window.location.pathname + (params.toString() ? `?${params.toString()}` : '') + window.location.hash;
        window.history.replaceState({}, '', nextUrl);
      }
    }
  }, [refreshAuth]);

  const openAuthModal = useCallback(
    (view: AuthModalView = 'welcome', onAfterAuth?: () => void, banner?: string) => {
      setModalView(view);
      setModalBanner(banner || null);
      setPendingAction(() => onAfterAuth || null);
      setModalOpen(true);
    },
    []
  );

  const closeAuthModal = useCallback(() => {
    setModalOpen(false);
    setModalBanner(null);
  }, []);

  const completeAuth = useCallback(
    (signedInUser: AuthUser): boolean => {
      setUser(signedInUser);
      setModalOpen(false);
      setModalBanner(null);
      const action = pendingAction;
      setPendingAction(null);
      if (action) {
        window.setTimeout(action, 40);
        return true;
      }
      return false;
    },
    [pendingAction]
  );

  const logout = useCallback(async () => {
    try {
      await fetch('/api/auth/logout', { method: 'POST' });
    } catch {
      // Clear local state regardless
    }
    setUser(null);
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        authConfig,
        loading,
        modalOpen,
        modalView,
        modalBanner,
        openAuthModal,
        closeAuthModal,
        setModalView,
        setModalBanner,
        refreshAuth,
        completeAuth,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside <AuthProvider>');
  }
  return ctx;
}
