'use client';

import React, { useState } from 'react';
import { SocialPost, FilterState } from '@/lib/types';
import {
  ArrowUpDown,
  Copy,
  Check,
  Video,
  Layers,
  Image as ImageIcon,
  Sparkles,
} from 'lucide-react';

interface TopPostsTableProps {
  posts: SocialPost[];
  sortBy: FilterState['sortBy'];
  sortOrder: FilterState['sortOrder'];
  onSortChange: (sortBy: FilterState['sortBy']) => void;
  onExplainPost?: (post: SocialPost) => void;
}

export function TopPostsTable({
  posts,
  sortBy,
  sortOrder,
  onSortChange,
  onExplainPost,
}: TopPostsTableProps) {
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const handleCopyCaption = (id: string, text: string) => {
    navigator.clipboard.writeText(text);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 2000);
  };

  const formatIcon = (format: string) => {
    switch (format) {
      case 'reel':
        return <Video className="w-3.5 h-3.5 text-red-400" />;
      case 'carousel':
        return <Layers className="w-3.5 h-3.5 text-rose-400" />;
      default:
        return <ImageIcon className="w-3.5 h-3.5 text-zinc-400" />;
    }
  };

  const formatBadge = (format: string) => {
    const base = 'inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[10px] font-semibold uppercase tracking-wider';
    switch (format) {
      case 'reel':
        return `${base} bg-red-950/60 text-red-300 border border-red-500/30`;
      case 'carousel':
        return `${base} bg-rose-950/60 text-rose-300 border border-rose-500/30`;
      default:
        return `${base} bg-zinc-800 text-zinc-300 border border-zinc-700`;
    }
  };

  return (
    <div className="rounded-2xl bg-[#121217] border border-[#22222d] overflow-hidden shadow-lg shadow-black/40">
      <div className="p-5 border-b border-[#22222d] flex items-center justify-between">
        <div>
          <h2 className="text-base font-bold text-white tracking-tight">Top Performing Content</h2>
          <p className="text-xs text-zinc-400">
            Ranked by {sortBy} ({posts.length} posts shown)
          </p>
        </div>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse text-xs">
          <thead>
            <tr className="bg-zinc-900/60 border-b border-zinc-800 text-[11px] font-semibold uppercase tracking-wider text-zinc-400">
              <th className="py-3 px-4">Post & Caption</th>
              <th className="py-3 px-3">Format</th>
              <th className="py-3 px-3 cursor-pointer hover:text-white" onClick={() => onSortChange('reach')}>
                <div className="flex items-center gap-1">
                  <span>Reach</span>
                  <ArrowUpDown className="w-3 h-3 text-zinc-400" />
                </div>
              </th>
              <th className="py-3 px-3 cursor-pointer hover:text-white" onClick={() => onSortChange('engagement')}>
                <div className="flex items-center gap-1">
                  <span>Eng. Rate</span>
                  <ArrowUpDown className="w-3 h-3 text-zinc-400" />
                </div>
              </th>
              <th className="py-3 px-3 cursor-pointer hover:text-white" onClick={() => onSortChange('likes')}>
                <div className="flex items-center gap-1">
                  <span>Likes</span>
                  <ArrowUpDown className="w-3 h-3 text-zinc-400" />
                </div>
              </th>
              <th className="py-3 px-3 cursor-pointer hover:text-white" onClick={() => onSortChange('saves')}>
                <div className="flex items-center gap-1">
                  <span>Saves</span>
                  <ArrowUpDown className="w-3 h-3 text-zinc-400" />
                </div>
              </th>
              <th className="py-3 px-3 cursor-pointer hover:text-white" onClick={() => onSortChange('date')}>
                <div className="flex items-center gap-1">
                  <span>Date</span>
                  <ArrowUpDown className="w-3 h-3 text-zinc-400" />
                </div>
              </th>
              <th className="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#22222d]">
            {posts.length === 0 ? (
              <tr>
                <td colSpan={8} className="py-8 text-center text-zinc-400">
                  No posts match your active filter criteria.
                </td>
              </tr>
            ) : (
              posts.map((post, idx) => (
                <tr key={post.id} className="hover:bg-zinc-900/40 transition-colors group">
                  <td className="py-3.5 px-4 max-w-xs sm:max-w-md">
                    <div className="flex items-start gap-2.5">
                      <span className="text-[11px] font-bold text-zinc-400 pt-0.5">
                        #{idx + 1}
                      </span>
                      <p className="text-zinc-200 line-clamp-2 leading-relaxed">
                        {post.caption}
                      </p>
                    </div>
                  </td>
                  <td className="py-3.5 px-3 whitespace-nowrap">
                    <span className={formatBadge(post.format)}>
                      {formatIcon(post.format)}
                      <span>{post.format}</span>
                    </span>
                  </td>
                  <td className="py-3.5 px-3 font-semibold text-white whitespace-nowrap">
                    {post.metrics.reach.toLocaleString()}
                  </td>
                  <td className="py-3.5 px-3 font-bold text-rose-400 whitespace-nowrap">
                    {post.metrics.engagementRate}%
                  </td>
                  <td className="py-3.5 px-3 text-zinc-300 whitespace-nowrap">
                    {post.metrics.likes.toLocaleString()}
                  </td>
                  <td className="py-3.5 px-3 text-amber-300 font-medium whitespace-nowrap">
                    {post.metrics.saves.toLocaleString()}
                  </td>
                  <td className="py-3.5 px-3 text-zinc-400 whitespace-nowrap">
                    {post.publishedAt.split('T')[0]}
                  </td>
                  <td className="py-3.5 px-4 text-right whitespace-nowrap">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => handleCopyCaption(post.id, post.caption)}
                        className="p-1.5 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-400 hover:text-white hover:bg-zinc-800 transition-colors"
                        title="Copy caption to clipboard"
                      >
                        {copiedId === post.id ? (
                          <Check className="w-3.5 h-3.5 text-emerald-400" />
                        ) : (
                          <Copy className="w-3.5 h-3.5" />
                        )}
                      </button>

                      {onExplainPost && (
                        <button
                          type="button"
                          onClick={() => onExplainPost(post)}
                          className="flex items-center gap-1 px-2 py-1 rounded-lg bg-red-950/60 border border-red-500/30 text-red-300 text-[11px] font-medium hover:bg-red-900/60 transition-colors"
                          title="Generate AI breakdown of why this post performed"
                        >
                          <Sparkles className="w-3 h-3 text-red-400" />
                          <span className="hidden sm:inline">AI Explain</span>
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
