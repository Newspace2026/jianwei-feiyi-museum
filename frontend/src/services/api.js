import http from './http'

// 接口封装层：页面只调用这些方法，不直接写 URL，方便统一维护后端路径
export const api = {
  // 站点与馆藏（公开接口）
  getHome: () => http.get('/site/home'),
  listHeritage: (params) => http.get('/heritage', { params }),
  getHeritage: (id) => http.get(`/heritage/${id}`),
  // 账号：普通登录 / 管理员登录 / 注册 / 当前登录人（silent 不弹错误提示）
  login: (payload) => http.post('/auth/login', payload),
  adminLogin: (payload) => http.post('/auth/admin-login', payload),
  register: (payload) => http.post('/auth/register', payload),
  me: () => http.get('/auth/me', { silent: true }),
  logout: () => http.post('/auth/logout'),
  // 收藏：列表 + 一个 toggle 接口完成收藏/取消
  favorites: () => http.get('/favorites'),
  toggleFavorite: (id) => http.post(`/favorites/${id}/toggle`),
  // AI 导览：提问与本人历史记录
  chat: (payload) => http.post('/chat', payload),
  chatHistory: () => http.get('/chat/history'),
  // 站内公告、热门榜单（公开接口）
  notices: (limit = 5) => http.get('/notices', { params: { limit } }),
  ranking: () => http.get('/ranking'),
  // 档案评论：列表公开，发表/删除需登录
  comments: (heritageId) => http.get(`/heritage/${heritageId}/comments`),
  addComment: (heritageId, content) => http.post('/comments', { heritageId, content }),
  deleteComment: (id) => http.delete(`/comments/${id}`),
  // 岁时雅集：活动列表、预约与取消、我的预约
  activities: () => http.get('/activities'),
  signup: (activityId) => http.post(`/signups/${activityId}`),
  cancelSignup: (activityId) => http.delete(`/signups/${activityId}`),
  mySignups: () => http.get('/profile/signups'),
  // 个人中心：资料统计、改昵称、改密码、最近浏览
  profile: () => http.get('/profile'),
  updateProfile: (username) => http.put('/profile', { username }),
  changePassword: (payload) => http.put('/profile/password', payload),
  history: () => http.get('/profile/history'),
  // 管理后台（后端会校验 ADMIN 角色）
  adminOverview: () => http.get('/admin/overview'),
  adminNotices: () => http.get('/admin/notices'),
  createNotice: (payload) => http.post('/admin/notices', payload),
  updateNotice: (id, payload) => http.put(`/admin/notices/${id}`, payload),
  deleteNotice: (id) => http.delete(`/admin/notices/${id}`),
  adminComments: () => http.get('/admin/comments'),
  setCommentStatus: (id, status) => http.patch(`/admin/comments/${id}/status`, { status }),
  deleteAdminComment: (id) => http.delete(`/admin/comments/${id}`),
  adminSignups: () => http.get('/admin/signups'),

  // ---- 观众互动 ----
  // 知识闯关：抽题、交卷、排行榜
  quizStart: (size = 6) => http.get('/quiz/start', { params: { size } }),
  quizSubmit: (answers) => http.post('/quiz/submit', { answers }),
  quizBoard: () => http.get('/quiz/board'),
  // 档案五星评分
  rating: (id) => http.get(`/heritage/${id}/rating`),
  rate: (id, score) => http.post(`/heritage/${id}/rating`, { score }),
  // 评论盖楼与点赞
  replyComment: (id, content) => http.post(`/comments/${id}/replies`, { content }),
  deleteReply: (id) => http.delete(`/comments/replies/${id}`),
  likeComment: (id) => http.post(`/comments/${id}/like`),
  // 心愿墙
  wishes: () => http.get('/wishes'),
  createWish: (payload) => http.post('/wishes', payload),
  supportWish: (id) => http.post(`/wishes/${id}/support`),

  // ---- 用户成长 ----
  growth: () => http.get('/growth/summary'),
  checkin: () => http.post('/growth/checkin'),
  messages: () => http.get('/messages'),
  readMessage: (id) => http.post(`/messages/${id}/read`),
  readAllMessages: () => http.post('/messages/read-all'),
  unread: () => http.get('/messages/unread', { silent: true }),
  myCodes: () => http.get('/profile/codes'),
  report: () => http.get('/insight/report'),

  // ---- 内容组织 ----
  heritageMap: () => http.get('/insight/map'),
  timeline: () => http.get('/insight/timeline'),
  topics: () => http.get('/topics'),
  topicDetail: (id) => http.get(`/topics/${id}`),
  hotKeywords: () => http.get('/insight/hot'),
  searchAssist: (q) => http.get('/insight/search-assist', { params: { q }, silent: true }),

  // ---- 后台 ----
  dashboard: () => http.get('/admin/dashboard'),
  adminTopics: () => http.get('/admin/topics'),
  createTopic: (payload) => http.post('/admin/topics', payload),
  updateTopic: (id, payload) => http.put(`/admin/topics/${id}`, payload),
  deleteTopic: (id) => http.delete(`/admin/topics/${id}`),
  adminWishes: () => http.get('/admin/wishes'),
  reviewWish: (id, status) => http.patch(`/admin/wishes/${id}/status`, { status }),
  adminQuestions: () => http.get('/admin/quiz'),
  addQuestion: (payload) => http.post('/admin/quiz', payload),
  deleteQuestion: (id) => http.delete(`/admin/quiz/${id}`),
  adminCodes: () => http.get('/admin/codes'),
  verifyCode: (code) => http.post('/admin/codes/verify', { code }),
  adminLogs: () => http.get('/admin/logs'),
  exportTypes: () => http.get('/admin/export/types'),
  exportUrl: (type) => `/api/admin/export/${type}`,
  createHeritage: (payload) => http.post('/admin/heritage', payload),
  updateHeritage: (id, payload) => http.put(`/admin/heritage/${id}`, payload),
  deleteHeritage: (id) => http.delete(`/admin/heritage/${id}`),
  updateUserStatus: (id, status) => http.patch(`/admin/users/${id}/status`, { status }),
  // 封面图片上传：必须用 FormData，浏览器会自动带上 multipart 边界
  uploadFile: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return http.post('/admin/files', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
