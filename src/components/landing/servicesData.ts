export interface TrendvexServiceItem {
  number: string;
  id: string;
  title: string;
  shortTagline: string;
  explanation: string;
  keyBenefits: string[];
  supportedPlatforms: 'YouTube & X' | 'YouTube' | 'X';
  accentGradient: string;
  accentBorder: string;
  badgeColor: string;
  metricPreview: string;
  detail: {
    whatItDoes: string;
    whoBenefits: string;
    informationAnalysed: string;
    resultsReceived: string;
    useCases: string[];
    supportedPlatforms: string;
    nextStep: string;
  };
}

export const TRENDVEX_SERVICES: TrendvexServiceItem[] = [
  {
    number: '01',
    id: 'link-analysis-workspace',
    title: 'LINK ANALYSIS & RESULTS WORKSPACE',
    shortTagline: 'Paste any public YouTube or X link and get instant structured results',
    explanation:
      'Enter a channel, video, Short, profile, or post URL directly on TRENDVEX and view your full breakdown in the same clean workspace — automatically saved to your account.',
    keyBenefits: [
      'Same fast results experience on both home and dashboard',
      'Automatic YouTube and X link detection',
      'Every checked link saved privately under your account',
    ],
    supportedPlatforms: 'YouTube & X',
    accentGradient: 'from-blue-500/25 via-cyan-500/15 to-transparent',
    accentBorder: 'hover:border-cyan-400/60',
    badgeColor: 'text-cyan-300 bg-cyan-500/15 border-cyan-400/30',
    metricPreview: 'Live Results Saved to Your Account',
    detail: {
      whatItDoes:
        'Accepts a public YouTube or X link, runs a multi-stage check, and displays a clear summary of visible performance, content structure, and practical next steps.',
      whoBenefits:
        'Creators, small businesses, social media managers, and marketing teams who want fast answers without switching tools.',
      informationAnalysed:
        'Public channel/profile identity, post or video details, visible interaction counts when available, hashtags, mentions, and message readability.',
      resultsReceived:
        'A structured results view inside the TRENDVEX workspace, saved automatically so you can revisit and compare it anytime.',
      useCases: [
        'Quickly checking a newly published YouTube video or X post',
        'Reviewing competitor or inspiration links before planning content',
        'Keeping a private archive of every link your team checks',
      ],
      supportedPlatforms: 'YouTube and X.',
      nextStep: 'Click "Analyse your Content" above or send an enquiry to learn more.',
    },
  },
  {
    number: '02',
    id: 'youtube-channel-insights',
    title: 'YOUTUBE CHANNEL & VIDEO ANALYTICS',
    shortTagline: 'Clear views, likes, comments, and engagement tracking for YouTube',
    explanation:
      'Review public YouTube channels, long-form videos, and Shorts with accurate visible metrics, calculated engagement rates, and upload context.',
    keyBenefits: [
      'Channel, video, and Shorts performance breakdowns',
      'Engagement rates calculated strictly from visible numbers',
      'Private metrics labeled honestly instead of faked',
    ],
    supportedPlatforms: 'YouTube',
    accentGradient: 'from-rose-500/25 via-orange-500/15 to-transparent',
    accentBorder: 'hover:border-rose-400/60',
    badgeColor: 'text-rose-300 bg-rose-500/15 border-rose-400/30',
    metricPreview: 'Views, Likes & Engagement Rate',
    detail: {
      whatItDoes:
        'Reads public YouTube channel and video details to present views, likes, comment totals, subscriber counts (when public), and transparent engagement formulas.',
      whoBenefits:
        'YouTube creators, educators, media brands, and marketing teams tracking upload performance.',
      informationAnalysed:
        'Public video views, likes, comment counts, publication dates, titles, descriptions, and available channel summaries.',
      resultsReceived:
        'Clean video and channel scorecards with factual metrics, visual comparisons, and clear notes whenever private metrics are not public.',
      useCases: [
        'Comparing engagement across videos and YouTube Shorts',
        'Spot-checking how recent launches perform after publishing',
        'Evaluating title clarity alongside real visible reactions',
      ],
      supportedPlatforms: 'YouTube.',
      nextStep: 'Paste a YouTube link to try it immediately, or enquire for team onboarding.',
    },
  },
  {
    number: '03',
    id: 'x-content-analysis',
    title: 'X POST & PROFILE INTELLIGENCE',
    shortTagline: 'Inspect post structure, hashtags, mentions, and opening clarity on X',
    explanation:
      'Understand how your X posts read before or after publishing by checking copy clarity, opening hooks, hashtags, mentions, and audience prompts.',
    keyBenefits: [
      'Post text, hashtag, and mention extraction',
      'Readability, opening line, and call-to-action checks',
      'Honest labeling when numeric counts are not publicly shared',
    ],
    supportedPlatforms: 'X',
    accentGradient: 'from-cyan-500/25 via-blue-600/15 to-transparent',
    accentBorder: 'hover:border-blue-400/60',
    badgeColor: 'text-blue-300 bg-blue-500/15 border-blue-400/30',
    metricPreview: 'Copy Clarity & Tag Checks',
    detail: {
      whatItDoes:
        'Evaluates public X posts and profiles for creator identity, wording clarity, conversation prompts, hashtags, mentions, and attached media presence.',
      whoBenefits:
        'Founders, creators, PR leads, and community teams posting regularly on X.',
      informationAnalysed:
        'Available post text, publication date, hashtags, mentions, links, questions, calls to action, and visible engagement counts when available.',
      resultsReceived:
        'Actionable copy feedback, tag and mention breakdowns, and clear data-coverage notes with zero invented statistics.',
      useCases: [
        'Checking whether a launch post includes a clear next action',
        'Spotting clutter from too many tags or missing reply prompts',
        'Improving hook strength and readability for short updates',
      ],
      supportedPlatforms: 'X.',
      nextStep: 'Paste an X link in the workspace above or contact us with questions.',
    },
  },
  {
    number: '04',
    id: 'ai-growth-recommendations',
    title: 'AI GROWTH INSIGHTS & IDEAS',
    shortTagline: 'Plain-English suggestions grounded in your actual content',
    explanation:
      'Turn visible metrics and post text into clear, practical next steps you can apply right away — written in straightforward human language.',
    keyBenefits: [
      'Easy-to-read recommendations without jargon',
      'Grounded in your actual post wording and visible results',
      'Clear notes separating facts from creative suggestions',
    ],
    supportedPlatforms: 'YouTube & X',
    accentGradient: 'from-violet-500/25 via-fuchsia-500/15 to-transparent',
    accentBorder: 'hover:border-fuchsia-400/60',
    badgeColor: 'text-fuchsia-300 bg-fuchsia-500/15 border-fuchsia-400/30',
    metricPreview: 'Plain-English Next Steps',
    detail: {
      whatItDoes:
        'Reviews your analysed YouTube or X content and highlights focused improvements for openings, message clarity, audience questions, and posting consistency.',
      whoBenefits:
        'Creators and lean marketing teams who want clear guidance instead of generic walls of text.',
      informationAnalysed:
        'Retrieved titles, captions, hashtags, mentions, visible reactions, and structural readability cues.',
      resultsReceived:
        'Prioritized, easy-to-understand tips explaining what to change next and why it matters.',
      useCases: [
        'Rewriting weak opening lines on future uploads',
        'Adding clear conversation prompts to spark more replies',
        'Turning one strong topic into multiple focused follow-up posts',
      ],
      supportedPlatforms: 'YouTube & X.',
      nextStep: 'Analyse any link to see personalized recommendations inside your workspace.',
    },
  },
  {
    number: '05',
    id: 'content-writing-studio',
    title: 'CONTENT WRITING',
    shortTagline: 'Turn rough ideas into ready-to-edit titles, captions, and hashtags',
    explanation:
      'Write faster with a guided drafting tool that turns a topic, audience, goal, and tone into a structured post you can copy in one tap or send to your calendar.',
    keyBenefits: [
      'Generates title, opening line, caption/script, and closing question',
      'Tailored voice and goal options for YouTube or X',
      'One-tap copy and direct save to your weekly calendar',
    ],
    supportedPlatforms: 'YouTube & X',
    accentGradient: 'from-pink-500/25 via-orange-500/15 to-transparent',
    accentBorder: 'hover:border-pink-400/60',
    badgeColor: 'text-pink-300 bg-pink-500/15 border-pink-400/30',
    metricPreview: 'Titles, Hooks & Captions',
    detail: {
      whatItDoes:
        'Takes your brief — platform, format, topic, audience, goal, and tone — and drafts a clean, ready-to-post structure you can edit freely.',
      whoBenefits:
        'Busy creators, founders, and social media managers who want consistent drafts without blank-page stress.',
      informationAnalysed:
        'Your chosen platform, format, topic summary, target audience, goal, and preferred writing tone.',
      resultsReceived:
        'Editable working title, opening line, caption or script body, closing call to action, suggested hashtags, and filming/timing tips.',
      useCases: [
        'Drafting a YouTube video description and opening hook',
        'Writing clear, engaging X posts in a consistent brand voice',
        'Moving finished drafts directly into your 7-day calendar',
      ],
      supportedPlatforms: 'YouTube & X.',
      nextStep: 'Sign in and open Content Writing from your TRENDVEX dashboard.',
    },
  },
  {
    number: '06',
    id: 'calendar-and-saved-reports',
    title: '7-DAY CALENDAR & SAVED REPORTS',
    shortTagline: 'Plan your week and revisit every past YouTube & X result anytime',
    explanation:
      'Stay consistent with a private browser-based 7-day content calendar, and search, filter, reopen, or remove any saved result inside your Reports archive.',
    keyBenefits: [
      'Visual 7-day planner with Draft and Ready-to-Post states',
      'Private planning notes that never auto-post to your accounts',
      'Searchable Reports archive synced to your verified account',
    ],
    supportedPlatforms: 'YouTube & X',
    accentGradient: 'from-orange-500/25 via-amber-400/15 to-transparent',
    accentBorder: 'hover:border-orange-400/60',
    badgeColor: 'text-orange-200 bg-orange-500/15 border-orange-400/30',
    metricPreview: 'Weekly Plan & Result History',
    detail: {
      whatItDoes:
        'Combines a lightweight 7-day publishing planner with a private, searchable archive of every YouTube and X analysis you run under your account.',
      whoBenefits:
        'Individual creators and teams who want organized weekly publishing and quick access to past results.',
      informationAnalysed:
        'Your saved YouTube and X analysis records, dates, creators, visible stats, and weekly planned post ideas.',
      resultsReceived:
        'A day-by-day 7-day content calendar and a filterable Reports history linked to your account.',
      useCases: [
        'Staging a full week of YouTube and X posts before production',
        'Reopening an earlier video or post analysis in one click',
        'Keeping your saved history organized across sign-ins',
      ],
      supportedPlatforms: 'YouTube & X.',
      nextStep: 'Create your account to save results and manage your weekly calendar.',
    },
  },
];
