<script setup>
import { computed, ref, watch } from 'vue'
import EvaluationPanel from './EvaluationPanel.vue'
import LocalText from './LocalText.vue'
import { language, retryTranslations, setLanguage, translationState } from './translation'

const userId = 'demo-user'
const cityLabels = {
  hangzhou: '杭州',
  '杭州市': '杭州',
}
const cityApiValues = { '杭州': '杭州市', hangzhou: '杭州市', '杭州市': '杭州市' }
const amenityLabels = {
  breakfast: '含早餐',
  gym: '健身房',
  laundry: '洗衣房',
  parking: '停车场',
  luggage_storage: '行李寄存',
  robot_service: '机器人服务',
  restaurant: '餐厅',
  taxi_service: '叫车服务',
  meeting_room: '会议室',
  accessibility: '无障碍设施',
  hair_dryer: '吹风机',
  towels: '毛巾',
}
const englishAmenityLabels = {
  breakfast: 'Breakfast', gym: 'Gym', laundry: 'Laundry', parking: 'Parking',
  luggage_storage: 'Luggage storage', robot_service: 'Robot service', restaurant: 'Restaurant',
  taxi_service: 'Taxi service', meeting_room: 'Meeting room', accessibility: 'Accessibility',
  hair_dryer: 'Hair dryer', towels: 'Towels',
}
const stateLabels = {
  CONNECTING: '连接中',
  COLLECTING_REQUIREMENTS: '收集需求',
  SEARCHING: '搜索中',
  OBSERVING_RESULTS: '分析结果',
  CLARIFICATION_REQUIRED: '需要补充信息',
  RECOMMENDED: '已生成推荐',
  ERROR: '发生错误',
}
const observationStatusLabels = {
  SUCCESS: '成功',
  PARTIAL: '部分完成',
  ERROR: '失败',
  NO_INVENTORY: '无库存',
  NO_FILTER_MATCH: '无筛选匹配',
  NO_HARD_CONSTRAINT_MATCH: '无硬条件匹配',
  NO_RESULTS: '无结果',
  NO_CANDIDATES: '无候选酒店',
  NO_MATCHES: '无符合项',
  MATCHES: '符合条件',
  AMAP_MCP: '高德路线已返回',
  UNAVAILABLE: '不可用',
  VERIFIED: '已复核',
  REJECTED: '复核未通过',
  NOT_APPLICABLE: '不适用',
  AWAITING_USER_CONFIRMATION: '等待用户确认',
  CANDIDATES_AVAILABLE: '存在可订候选',
  HARD_FILTERED: '已完成硬条件过滤',
}
const observationToolLabels = {
  requirement_analysis: '需求分析',
  memory_fetch: '长期偏好读取',
  hotel_list: '酒店与房型查询',
  distance_calculation: '高德路线查询',
  reviews_extraction: '酒店评价提取',
  review_matching: '酒店评价匹配',
  multiple_ranking: '候选排序',
  recommendation_validation: '最终推荐复核',
  condition_relax: '条件放宽确认',
  recommendation_duration: '本轮处理耗时',
  visited_nodes: '本会话经过的节点',
  'spring-ai-alibaba-react-agent': 'ReAct 智能体',
}
const englishStateLabels = {
  CONNECTING: 'Connecting', COLLECTING_REQUIREMENTS: 'Collecting requirements', SEARCHING: 'Searching',
  OBSERVING_RESULTS: 'Analyzing results', CLARIFICATION_REQUIRED: 'More information needed',
  RECOMMENDED: 'Recommendations ready', ERROR: 'Error',
}
const englishStatusLabels = {
  SUCCESS: 'Success', PARTIAL: 'Partial', ERROR: 'Error', NO_INVENTORY: 'No inventory',
  NO_FILTER_MATCH: 'No filter matches', NO_HARD_CONSTRAINT_MATCH: 'No hard-condition matches',
  NO_RESULTS: 'No results', NO_CANDIDATES: 'No candidates', NO_MATCHES: 'No matches',
  MATCHES: 'Matches', AMAP_MCP: 'Amap routes returned', UNAVAILABLE: 'Unavailable',
  VERIFIED: 'Verified', REJECTED: 'Verification failed', NOT_APPLICABLE: 'Not applicable',
  AWAITING_USER_CONFIRMATION: 'Awaiting confirmation', CANDIDATES_AVAILABLE: 'Candidates available',
  HARD_FILTERED: 'Hard conditions filtered',
}
const englishToolLabels = {
  requirement_analysis: 'Requirement analysis', memory_fetch: 'Long-term preferences',
  hotel_list: 'Hotel and room search', distance_calculation: 'Amap route search',
  reviews_extraction: 'Review extraction', review_matching: 'Review matching',
  multiple_ranking: 'Candidate ranking', recommendation_validation: 'Recommendation verification',
  condition_relax: 'Condition adjustment', recommendation_duration: 'Turn processing time',
  visited_nodes: 'Nodes visited',
  'spring-ai-alibaba-react-agent': 'ReAct agent',
}
const translations = {
  zh: {
    discover: '发现',
    home: '首页',
    recommendation: '推荐',
    matchScore: '匹配分',
    recommendationNav: '推荐',
    baselineNav: 'Baseline',
    baselineHistoryTitle: 'Baseline 会话历史',
    baselineDescription: '筛选流程与推荐页相同，多维评分由后端固定公式计算，不调用排序模型。',
    staticDataset: '静态酒店数据',
    tagline: '用心发现理想酒店',
    homeEyebrow: '开启下一段旅程',
    homeTitle: '美好旅程',
    homeTitleEmphasis: '从理想住宿开始。',
    homeDescription: '选择目的地和日期，查找符合行程安排的酒店与房型。',
    destination: '目的地',
    destinationPlaceholder: '你想去哪里？',
    checkIn: '入住日期',
    checkOut: '退房日期',
    chooseDate: '请选择日期',
    search: '搜索酒店',
    searching: '正在搜索…',
    searchResults: '搜索结果',
    hotels: '家酒店',
    searchingRooms: '正在查询可订房间…',
    noHotels: '这些日期暂无可订酒店，请尝试更换目的地或日期。',
    rating: '分',
    perNight: ' / 晚',
    viewRooms: '查看酒店详情',
    roomOptions: '可选房型',
    breakfastIncluded: '含早餐',
    breakfastExcluded: '不含早餐',
    noRoomInfo: '暂无房型信息。',
    homePrompt: '准备去哪里？',
    homePromptDescription: '选择目的地和日期，查看当前模拟数据中的可订酒店。',
    recommendDescription: '告诉我们你的需求，智能助手会为你搜索、比较并不断优化推荐。',
    assistantLabel: '酒店智能推荐助手',
    companion: '专属旅行助手',
    chatTitle: '一起找到理想住宿',
    historyTitle: '会话历史',
    historyDetail: '记录详情',
    selectHistory: '选择一条会话记录查看详情。',
    continueConversation: '继续对话',
    newSession: '新建会话',
    untitledSession: '新会话',
    noHistory: '暂无会话记录。',
    deleteSession: '删除会话',
    confirmDelete: '确定删除这条会话及其消息吗？此操作无法撤销，已提取的长期偏好仍会保留。',
    historyLoading: '正在加载会话…',
    loading: '正在查询房态并匹配你的偏好',
    replyDuration: '本轮处理耗时',
    milliseconds: '毫秒',
    describeNeeds: '描述酒店需求',
    example: '例如：杭州，2026-11-20 至 2026-11-21，预算 1000，必须有吹风机',
    dateHelp: '请提供目的地、入住和退房日期（日期格式：YYYY-MM-DD）。',
    send: '发送',
    sendNeeds: '发送需求',
    observations: '助手观察结果',
    shortlist: '精选推荐',
    bestMatches: '最适合你的酒店',
    mustHaves: '所有推荐都会优先满足你的必要条件。',
    recommendationsPrompt: '告诉我们目的地和出行日期后，精选酒店将显示在这里。',
    recommendation: '推荐',
    hotelRating: '酒店评分',
    sourcePrice: '来源房价（币种未注明）',
    details: '酒店详情',
    detailSubtitle: '酒店信息、设施、房型库存与评价',
    back: '返回',
    hotelId: '酒店编号',
    city: '城市',
    province: '省份',
    district: '区县',
    address: '地址',
    phone: '联系电话',
    ratingValue: '评分',
    price: '参考房价',
    breakfast: '早餐',
    amenities: '设施',
    keywords: '关键词',
    longitude: '经度',
    latitude: '纬度',
    openingYear: '开业年份',
    renovationYear: '装修年份',
    image: '图片地址',
    gym: '健身房',
    laundry: '洗衣服务',
    parking: '停车场',
    luggageStorage: '行李寄存',
    robotService: '机器人服务',
    restaurant: '餐厅',
    taxiService: '叫车服务',
    meetingRoom: '会议室',
    accessibility: '无障碍设施',
    roomId: '房型编号',
    roomName: '房型名称',
    availableFrom: '库存开始日期',
    availableTo: '库存结束日期',
    hairDryer: '吹风机',
    towels: '毛巾',
    reviews: '酒店评价',
    reviewId: '评价编号',
    reviewRating: '评价评分',
    reviewDate: '评价时间',
    reviewContent: '评价内容',
    previousPage: '上一页',
    nextPage: '下一页',
    noReviews: '暂无评价记录。',
    noRoomInfo: '暂无房型信息。',
    route: '路线信息',
    routeUnavailable: '路线信息暂不可用。',
    unknown: '未提供',
    yourRating: '你的评分',
    shareExperience: '有什么值得分享？',
    saveReview: '保存评价',
    writeReview: '撰写入住评价',
    currentSearch: '当前搜索条件',
    maxPerNight: '每晚最高',
    footer: '静态酒店数据 · 不提供预订或支付',
    requiredFields: '请填写目的地、入住日期和退房日期。',
    invalidDateRange: '退房日期必须晚于入住日期。',
    reviewRequired: '请填写评价内容后再保存。',
    feedbackSaved: '感谢反馈！评价已保存，并可用于改进此演示用户后续收到的推荐。',
    connectionError: '无法连接到服务，请检查后端是否已启动。',
    genericError: '操作失败，请稍后重试。',
    timeoutError: '请求超时，请稍后重试。',
    pageTitle: '酒店筛选助手',
    brand: '住选',
    hotelsIn: '的酒店',
    yes: '是',
    no: '否',
    kilometer: '公里',
    hour: '小时',
    minute: '分钟',
    reviewPagination: '酒店评价分页',
    page: '第',
    pageSuffix: '页',
    selectionReasons: '选择理由',
    requiredSatisfied: '满足必要条件',
    preferenceSatisfied: '满足偏好',
    preferenceUnmet: '未满足偏好',
    preferenceUnknown: '未知偏好',
    appliedConditions: '已确认并实际应用的条件调整',
    priorityFacility: '优先设施',
    generalFacility: '一般设施',
    budget: '每晚最高预算',
    requiredFacility: '必需设施',
    dates: '入住日期',
    priorityPrice: '优先每晚最高价格',
    generalPrice: '一般每晚最高价格',
    priorityMinPrice: '优先每晚最低价格',
    generalMinPrice: '一般每晚最低价格',
    secondaryMaxPrice: '次要每晚最高价格',
    secondaryMinPrice: '次要每晚最低价格',
    secondaryFacility: '次要设施',
    priorityReview: '优先评价偏好',
    generalReview: '一般评价偏好',
    secondaryReview: '次要评价偏好',
    unverifiedFacility: '未知设施',
    routeDestination: '路线目的地',
    transportModes: '交通方式',
    nearTransit: '靠近公共交通',
    declinedAdjustment: '已拒绝的调整',
    evaluation: '评估结果',
    sessionEvaluation: '会话评估结果',
    modelCalls: '模型调用次数',
    times: '次',
    hardRate: '满足硬条件率',
    preferenceRate: '满足偏好率',
    errorRate: '会话错误率',
    evaluationNote: '模型调用次数按会话累计，含记忆更新和格式重试，不含模型客户端内部的 HTTP 重试。硬条件按各轮推荐酒店累计；偏好按各轮酒店与偏好项累计，重复推荐分别计数，未知计入分母。',
    unknownCount: '未知',
    items: '项',
    errorRateNote: '错误率为当前会话已进入处理的失败消息请求数 / 总请求数。',
    incompleteEvaluation: '旧会话仅保留升级前最近一轮及升级后的评估数据，调用次数和满足率不完整；错误率仍按已记录请求累计。',
    translationLoading: '正在本机下载模型或翻译，首次使用可能较慢。',
    translationFailed: '部分内容本机翻译失败，当前显示原文。',
    retryTranslation: '重试翻译',
    machineTranslationNote: '动态内容由本机机器翻译，仅供参考；悬停译文可查看原文。',
    switchLanguage: 'Switch to English',
  },
  en: {
    discover: 'Discover', home: 'Home', recommendation: 'Recommendation', matchScore: 'match score',
    recommendationNav: 'Recommendations', baselineNav: 'Baseline',
    baselineHistoryTitle: 'Baseline history',
    baselineDescription: 'The same search flow, with scores calculated by a fixed backend formula instead of the ranking model.',
    staticDataset: 'Static hotel dataset',
    tagline: 'Find your ideal stay', homeEyebrow: 'START YOUR NEXT JOURNEY',
    homeTitle: 'A great journey', homeTitleEmphasis: 'starts with a great stay.',
    homeDescription: 'Choose a destination and dates to find hotels and rooms for your trip.',
    destination: 'Destination', destinationPlaceholder: 'Where would you like to go?',
    checkIn: 'Check-in', checkOut: 'Check-out', chooseDate: 'Choose a date',
    search: 'Search hotels', searching: 'Searching…', searchResults: 'SEARCH RESULTS',
    hotels: 'hotels', searchingRooms: 'Checking room availability…',
    noHotels: 'No rooms are available for these dates. Try another destination or date.',
    rating: 'points', perNight: ' / night', viewRooms: 'View hotel details',
    roomOptions: 'Room options', breakfastIncluded: 'Breakfast included',
    breakfastExcluded: 'Breakfast not included', noRoomInfo: 'No room information available.',
    homePrompt: 'Where are you going?',
    homePromptDescription: 'Choose a destination and dates to search the demonstration dataset.',
    recommendDescription: 'Describe your needs and the assistant will search and compare hotels.',
    assistantLabel: 'Hotel recommendation assistant', companion: 'YOUR TRAVEL ASSISTANT',
    chatTitle: 'Find your ideal stay', historyTitle: 'Conversation history', historyDetail: 'Conversation details',
    selectHistory: 'Select a conversation to view its details.', continueConversation: 'Continue conversation',
    newSession: 'New conversation', untitledSession: 'New conversation', noHistory: 'No conversations yet.',
    deleteSession: 'Delete conversation',
    confirmDelete: 'Delete this conversation and its messages? Extracted long-term preferences will remain.',
    historyLoading: 'Loading conversation…', loading: 'Checking rooms and matching preferences',
    replyDuration: 'Turn processing time', milliseconds: 'ms',
    describeNeeds: 'Describe your hotel needs',
    example: 'For example: Hangzhou, 2026-11-20 to 2026-11-21, budget 1000, hair dryer required',
    dateHelp: 'Provide a destination, check-in and check-out dates (YYYY-MM-DD).',
    send: 'Send', sendNeeds: 'Send request', observations: 'ASSISTANT OBSERVATIONS',
    shortlist: 'CURATED PICKS', bestMatches: 'Hotels for you',
    mustHaves: 'Recommended hotels are checked against your required conditions.',
    recommendationsPrompt: 'Tell us your destination and dates to see hotel recommendations.',
    hotelRating: 'Hotel rating', sourcePrice: 'Source room price (currency unspecified)',
    details: 'Hotel details', detailSubtitle: 'HOTEL DETAILS, AMENITIES, ROOMS AND REVIEWS',
    back: 'Back', hotelId: 'Hotel ID', city: 'City', province: 'Province', district: 'District',
    address: 'Address', phone: 'Phone', ratingValue: 'Rating', price: 'Reference room price',
    breakfast: 'Breakfast', amenities: 'Amenities', keywords: 'Keywords', longitude: 'Longitude',
    latitude: 'Latitude', openingYear: 'Opening year', renovationYear: 'Renovation year',
    image: 'Image', gym: 'Gym', laundry: 'Laundry', parking: 'Parking',
    luggageStorage: 'Luggage storage', robotService: 'Robot service', restaurant: 'Restaurant',
    taxiService: 'Taxi service', meetingRoom: 'Meeting room', accessibility: 'Accessibility',
    roomId: 'Room ID', roomName: 'Room name', availableFrom: 'Available from',
    availableTo: 'Available to', hairDryer: 'Hair dryer', towels: 'Towels', reviews: 'Hotel reviews',
    reviewId: 'Review ID', reviewRating: 'Review rating', reviewDate: 'Review date',
    reviewContent: 'Review', previousPage: 'Previous', nextPage: 'Next', noReviews: 'No reviews available.',
    route: 'Route', routeUnavailable: 'Route information is unavailable.', unknown: 'Unknown',
    yourRating: 'Your rating', shareExperience: 'What would you like to share?', saveReview: 'Save review',
    writeReview: 'Write a review', currentSearch: 'CURRENT SEARCH', maxPerNight: 'Maximum per night',
    footer: 'Static hotel data · no reservations or payments',
    requiredFields: 'Provide a destination and check-in and check-out dates.',
    invalidDateRange: 'Check-out must be after check-in.', reviewRequired: 'Enter a review before saving.',
    feedbackSaved: 'Thank you! Your review has been saved.',
    connectionError: 'Cannot connect to the service. Check whether the backend is running.',
    genericError: 'The operation failed. Please try again.',
    timeoutError: 'The request timed out. Please try again.', pageTitle: 'Hotel Selection Assistant',
    brand: 'Hotel Select', hotelsIn: ' hotels', yes: 'Yes', no: 'No', kilometer: 'km',
    hour: 'hr', minute: 'min', reviewPagination: 'Hotel review pages', page: 'Page',
    pageSuffix: '', selectionReasons: 'Reasons', requiredSatisfied: 'Required conditions met',
    preferenceSatisfied: 'Preferences met', preferenceUnmet: 'Preferences not met',
    preferenceUnknown: 'Unknown preferences', appliedConditions: 'Confirmed and applied changes',
    priorityFacility: 'Priority amenity', generalFacility: 'General amenity',
    budget: 'Maximum nightly budget', requiredFacility: 'Required amenity', dates: 'Stay dates',
    priorityPrice: 'Priority maximum nightly price', generalPrice: 'General maximum nightly price',
    priorityMinPrice: 'Priority minimum nightly price', generalMinPrice: 'General minimum nightly price',
    secondaryMaxPrice: 'Secondary maximum nightly price', secondaryMinPrice: 'Secondary minimum nightly price',
    secondaryFacility: 'Secondary amenity', priorityReview: 'Priority review preference',
    generalReview: 'General review preference', secondaryReview: 'Secondary review preference',
    unverifiedFacility: 'Unknown amenity', routeDestination: 'Route destination', transportModes: 'Transport',
    nearTransit: 'Near public transit', declinedAdjustment: 'Declined adjustment',
    evaluation: 'Evaluation', sessionEvaluation: 'SESSION EVALUATION', modelCalls: 'Model calls',
    times: 'calls', hardRate: 'Hard conditions met', preferenceRate: 'Preferences met',
    errorRate: 'Session error rate',
    evaluationNote: 'Model calls are counted across the session, including memory updates and JSON retries but excluding HTTP retries. Hard conditions and preferences are counted across recommendation turns; repeated recommendations count again and unknown preferences remain in the denominator.',
    unknownCount: 'Unknown', items: 'items',
    errorRateNote: 'Error rate is failed message requests divided by message requests processed in this session.',
    incompleteEvaluation: 'Older conversations retain only their last pre-upgrade evaluation and later results, so call and preference totals are incomplete. Error rate uses recorded requests.',
    translationLoading: 'Downloading a local model or translating. First use may take a while.',
    translationFailed: 'Local translation failed for some content; the original is shown.',
    retryTranslation: 'Retry translation',
    machineTranslationNote: 'Dynamic content is translated locally by machine. Hover over a translation to see the original.',
    switchLanguage: '切换到中文',
  },
}
watch(language, value => {
  document.documentElement.lang = value === 'zh' ? 'zh-CN' : 'en'
  document.title = translations[value].pageTitle
}, { immediate: true })
const activePage = ref('home')
const sessionId = ref('')
const chatPages = {
  recommendation: emptyConversation(),
  baseline: emptyConversation(),
}
const historySessions = ref([])
const historySelection = ref(null)
const historyLoaded = ref(false)
const historyBusy = ref(false)
const feedbackBusy = ref(false)
const homeCity = ref('杭州市')
const checkIn = ref('')
const checkOut = ref('')
const hotelResults = ref([])
const homeSearched = ref(false)
const homeLoading = ref(false)
const hotelDetail = ref(null)
const detailLoading = ref(false)
const detailReturnPage = ref('home')
const reviewPage = ref(1)
const draft = ref('')
const messages = ref([])
const recommendations = ref([])
const observations = ref([])
const evaluation = ref(null)
const requirements = ref(null)
const state = ref('CONNECTING')
const loading = ref(false)
const error = ref('')
const feedback = ref({})
const showFeedback = ref(null)
const checkInPicker = ref(null)
const checkOutPicker = ref(null)
const sessionBusy = computed(() => loading.value || historyBusy.value || feedbackBusy.value)
const canSend = computed(() => Boolean(sessionId.value) && !sessionBusy.value && draft.value.trim().length > 0)
const breadcrumbLabel = computed(() => {
  const labels = {
    home: 'home',
    history: 'historyTitle',
    'baseline-history': 'baselineHistoryTitle',
    'hotel-detail': 'details',
    baseline: 'baselineNav',
  }
  return t(labels[activePage.value] || 'recommendationNav')
})
const historyPageTitle = computed(() => t(activePage.value === 'baseline-history' ? 'baselineHistoryTitle' : 'historyTitle'))
const visibleHistorySessions = computed(() => historySessions.value.filter(item => sessionRanking(item) === historyRanking()))
const recommendationEvidence = computed(() => {
  const evidence = new Map()
  for (const message of messages.value) {
    for (const card of message.hotelCards || []) evidence.set(card.hotelId, card)
  }
  return evidence
})
const reviewPageCount = computed(() => Math.ceil((hotelDetail.value?.reviews?.length || 0) / 3))
const paginatedReviews = computed(() => {
  const start = (reviewPage.value - 1) * 3
  return hotelDetail.value?.reviews?.slice(start, start + 3) || []
})

function t(key) {
  return translations[language.value][key]
}

function cityLabel(city) {
  const key = city?.trim().toLowerCase()
  if (language.value === 'en' && (key === 'hangzhou' || key === '杭州市' || key === '杭州')) return 'Hangzhou'
  return cityLabels[key] || city
}

function cityApiValue(city) {
  const value = city.trim()
  return cityApiValues[value] || cityApiValues[value.toLowerCase()] || value
}

function amenityLabel(amenity) {
  const key = amenity.trim().toLowerCase()
  return (language.value === 'en' ? englishAmenityLabels : amenityLabels)[key] || amenity.trim()
}

function breakfastLabel(value) {
  if (value === true) return t('breakfastIncluded')
  if (value === false) return t('breakfastExcluded')
  return t('unknown')
}

function booleanLabel(value) {
  if (value === true) return t('yes')
  if (value === false) return t('no')
  return t('unknown')
}

function displayFields(fields) {
  return fields.map(([label, value]) => [
    label,
    value === null || value === undefined || value === '' ? t('unknown') : value,
  ])
}

function hotelFields(detail) {
  const hotel = detail.hotel
  return displayFields([
    [t('hotelId'), hotel.id],
    [t('city'), cityLabel(hotel.city)],
    [t('province'), hotel.province],
    [t('district'), hotel.district],
    [t('address'), hotel.address],
    [t('phone'), hotel.phone],
    [t('ratingValue'), hotel.rating],
    [t('amenities'), detail.amenities?.map(amenityLabel).join('、')],
    [t('openingYear'), hotel.openingYear],
    [t('renovationYear'), hotel.renovationYear],
    [t('gym'), booleanLabel(hotel.gym)],
    [t('laundry'), booleanLabel(hotel.laundry)],
    [t('parking'), booleanLabel(hotel.parking)],
    [t('luggageStorage'), booleanLabel(hotel.luggageStorage)],
    [t('robotService'), booleanLabel(hotel.robotService)],
    [t('restaurant'), booleanLabel(hotel.restaurant)],
    [t('taxiService'), booleanLabel(hotel.taxiService)],
    [t('meetingRoom'), booleanLabel(hotel.meetingRoom)],
    [t('accessibility'), booleanLabel(hotel.accessibility)],
  ])
}

function roomFields(room) {
  return displayFields([
    [t('price'), room.pricePerNight],
    [t('breakfast'), breakfastLabel(room.breakfast)],
  ])
}

function reviewFields(review) {
  return displayFields([
    [t('reviewId'), review.reviewId],
    [t('reviewRating'), review.rating],
    [t('reviewDate'), review.createdAt?.slice(0, 10)],
    [t('reviewContent'), review.content],
  ])
}

function routeModeLabel(mode) {
  const labels = language.value === 'en'
    ? { walking: 'Walking', driving: 'Driving', transit: 'Public transit', cycling: 'Cycling' }
    : { walking: '步行', driving: '驾车', transit: '公共交通', cycling: '骑行' }
  return labels[mode] || mode
}

function routeDistance(meters) {
  return `${(meters / 1000).toFixed(1)} ${t('kilometer')}`
}

function routeDuration(seconds) {
  const minutes = Math.round(seconds / 60)
  return minutes >= 60
    ? `${Math.floor(minutes / 60)} ${t('hour')} ${minutes % 60} ${t('minute')}`
    : `${minutes} ${t('minute')}`
}

function stateLabel(value) {
  return (language.value === 'en' ? englishStateLabels : stateLabels)[value] || value
}

function toolLabel(value) {
  return (language.value === 'en' ? englishToolLabels : observationToolLabels)[value] || value
}

function visitedNodePath(summary) {
  return (summary || '').split(',').filter(Boolean).map(toolLabel).join(' → ')
}

function statusLabel(value) {
  return (language.value === 'en' ? englishStatusLabels : observationStatusLabels)[value] || value
}

function errorMessage(cause) {
  if (cause instanceof TypeError && cause.message === 'Failed to fetch') {
    return t('connectionError')
  }
  return cause.message || t('genericError')
}

async function request(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...options.headers },
  })
  const body = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(body.message || (response.status === 504 ? t('timeoutError') : `请求失败（${response.status}）`))
  }
  return body
}

function emptyConversation() {
  return {
    sessionId: '',
    messages: [],
    recommendations: [],
    observations: [],
    evaluation: null,
    requirements: null,
    state: 'CONNECTING',
    draft: '',
  }
}

function conversationSnapshot() {
  return {
    sessionId: sessionId.value,
    messages: messages.value.map(message => ({ ...message })),
    recommendations: [...recommendations.value],
    observations: [...observations.value],
    evaluation: evaluation.value,
    requirements: requirements.value,
    state: state.value,
    draft: draft.value,
  }
}

function applySnapshot(snapshot) {
  sessionId.value = snapshot.sessionId
  messages.value = snapshot.messages
  recommendations.value = snapshot.recommendations
  observations.value = snapshot.observations
  evaluation.value = snapshot.evaluation
  requirements.value = snapshot.requirements
  state.value = snapshot.state
  draft.value = snapshot.draft
}

function readSessionModes() {
  try {
    const value = JSON.parse(sessionStorage.getItem('hotel-session-modes') || '{}')
    return value && typeof value === 'object' ? value : {}
  } catch {
    return {}
  }
}

function rememberMode(id, page) {
  if (!id) return
  const modes = readSessionModes()
  modes[id] = page
  sessionStorage.setItem('hotel-session-modes', JSON.stringify(modes))
}

function isChatPage(page) {
  return page === 'recommendation' || page === 'baseline'
}

function isHistoryPage(page) {
  return page === 'history' || page === 'baseline-history'
}

function historyRanking(page = activePage.value) {
  return page === 'baseline-history' ? 'baseline' : 'model'
}

function sessionRanking(item) {
  if (item?.ranking === 'baseline' || readSessionModes()[item?.sessionId] === 'baseline') return 'baseline'
  return 'model'
}

function resetConversation() {
  sessionId.value = ''
  messages.value = []
  recommendations.value = []
  observations.value = []
  evaluation.value = null
  requirements.value = null
  state.value = 'CONNECTING'
  draft.value = ''
  showFeedback.value = null
  feedback.value = {}
}

function attachHotelCards(conversationMessages, reply) {
  const result = conversationMessages.map(message => ({ ...message }))
  const appliedRelaxations = reply.requirements?.appliedRelaxations || []
  if (!reply.hotelCards?.length && !appliedRelaxations.length) return result
  for (let index = result.length - 1; index >= 0; index -= 1) {
    if (result[index].role === 'agent' && result[index].text === reply.message) {
      result[index].hotelCards = reply.hotelCards || []
      result[index].appliedRelaxations = appliedRelaxations
      break
    }
  }
  return result
}

function filled(value) {
  return value != null && String(value).trim() !== ''
}

function structuredRequirements(value) {
  if (!value) return []
  const money = (amount) => filled(amount) ? `${amount}${t('perNight')}` : ''
  const list = (items, map = (item) => item) => (items || []).filter(filled).map(map).join('、')
  const declined = value.declinedRelaxation
  const separator = declined?.indexOf('=') ?? -1
  const rows = [
    [t('destination'), value.city ? cityLabel(value.city) : ''],
    [t('checkIn'), value.checkIn || ''],
    [t('checkOut'), value.checkOut || ''],
    [t('routeDestination'), value.destination || ''],
    [t('transportModes'), list(value.transportModes, routeModeLabel)],
    [t('nearTransit'), value.preferNearTransit ? t('yes') : ''],
    [t('priorityPrice'), money(value.maxPricePerNight)],
    [t('priorityMinPrice'), money(value.minPricePerNight)],
    [t('generalPrice'), money(value.generalMaxPricePerNight)],
    [t('generalMinPrice'), money(value.generalMinPricePerNight)],
    [t('secondaryMaxPrice'), money(value.secondaryMaxPricePerNight)],
    [t('secondaryMinPrice'), money(value.secondaryMinPricePerNight)],
    [t('priorityFacility'), list(value.requiredAmenities, amenityLabel)],
    [t('generalFacility'), list(value.generalAmenities, amenityLabel)],
    [t('secondaryFacility'), list(value.secondaryAmenities, amenityLabel)],
    [t('priorityReview'), list(value.priorityReviewPreferences)],
    [t('generalReview'), list(value.generalReviewPreferences)],
    [t('secondaryReview'), list(value.secondaryReviewPreferences)],
    [t('unverifiedFacility'), list(value.unverifiedAmenities, amenityLabel)],
    [t('declinedAdjustment'), separator < 0 ? (declined || '')
      : `${relaxationLabel(declined.slice(0, separator))} ${declined.slice(separator + 1)}`],
  ]
  return rows.filter(([, content]) => filled(content)).map(([label, content]) => ({ label, value: String(content) }))
}

function relaxationLabel(condition) {
  const [kind, amenity] = condition.split(':', 2)
  if (kind === 'priorityAmenity' || kind === 'generalAmenity') {
    return `${t(kind === 'priorityAmenity' ? 'priorityFacility' : 'generalFacility')}: ${amenityLabel(amenity || '')}`
  }
  return ({
    budget: t('budget'),
    amenity: t('requiredFacility'),
    dates: t('dates'),
    city: t('city'),
    priorityPrice: t('priorityPrice'),
    generalPrice: t('generalPrice'),
    priorityMinPrice: t('priorityMinPrice'),
    generalMinPrice: t('generalMinPrice'),
  })[kind] || condition
}

function applyConversation(reply, conversationMessages) {
  resetConversation()
  sessionId.value = reply.sessionId
  state.value = reply.state
  requirements.value = reply.requirements
  recommendations.value = reply.recommendations || []
  observations.value = reply.observations || []
  evaluation.value = reply.evaluation || null
  messages.value = attachHotelCards(conversationMessages, reply)
}

async function loadHistory() {
  historySessions.value = await request(`/api/agent/sessions?${new URLSearchParams({ userId })}`)
  historyLoaded.value = true
}

async function createSession() {
  if (sessionBusy.value) return
  historyBusy.value = true
  error.value = ''
  try {
    const reply = await request('/api/agent/sessions', {
      method: 'POST',
      body: JSON.stringify({
        userId,
        ranking: activePage.value === 'baseline' ? 'baseline' : 'model',
      }),
    })
    applyConversation(reply, [{ role: 'agent', text: reply.message }])
    if (isChatPage(activePage.value)) {
      rememberMode(sessionId.value, activePage.value)
      chatPages[activePage.value] = conversationSnapshot()
    }
    await loadHistory()
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    historyBusy.value = false
  }
}

async function selectHistory(id) {
  if (sessionBusy.value) return
  historyBusy.value = true
  error.value = ''
  try {
    const history = await request(`/api/agent/sessions/${encodeURIComponent(id)}?${new URLSearchParams({ userId })}`)
    history.messages = attachHotelCards(history.messages, history.latestReply)
    historySelection.value = history
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    historyBusy.value = false
  }
}

function continueConversation() {
  if (!historySelection.value || sessionBusy.value) return
  const id = historySelection.value.latestReply.sessionId
  const summary = historySessions.value.find(item => item.sessionId === id)
  const page = sessionRanking(summary || { sessionId: id }) === 'baseline' ? 'baseline' : 'recommendation'
  if (isChatPage(activePage.value)) chatPages[activePage.value] = conversationSnapshot()
  if (sessionId.value !== id || activePage.value !== page) {
    applyConversation(historySelection.value.latestReply, historySelection.value.messages)
  }
  chatPages[page] = conversationSnapshot()
  activePage.value = page
  error.value = ''
}

async function deleteSession(id) {
  if (sessionBusy.value || !window.confirm(t('confirmDelete'))) return
  historyBusy.value = true
  error.value = ''
  try {
    await request(`/api/agent/sessions/${encodeURIComponent(id)}?${new URLSearchParams({ userId })}`, { method: 'DELETE' })
    if (sessionId.value === id) resetConversation()
    const modes = readSessionModes()
    delete modes[id]
    sessionStorage.setItem('hotel-session-modes', JSON.stringify(modes))
    if (chatPages.recommendation.sessionId === id) chatPages.recommendation = emptyConversation()
    if (chatPages.baseline.sessionId === id) chatPages.baseline = emptyConversation()
    if (historySelection.value?.latestReply.sessionId === id) historySelection.value = null
    await loadHistory()
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    historyBusy.value = false
  }
}

async function openPage(page) {
  if (sessionBusy.value || page === activePage.value) return
  if (isChatPage(activePage.value)) chatPages[activePage.value] = conversationSnapshot()
  activePage.value = page
  error.value = ''
  if (isChatPage(page)) {
    if (chatPages[page].sessionId) {
      applySnapshot(chatPages[page])
      return
    }
    await restoreChat(page)
    return
  }
  if (!isHistoryPage(page)) return
  const selectedId = historySelection.value?.latestReply.sessionId
  const selected = historySessions.value.find(item => item.sessionId === selectedId)
  if (!selected || sessionRanking(selected) !== historyRanking(page)) historySelection.value = null
  historyBusy.value = true
  try {
    await loadHistory()
    if (historySelection.value) {
      const currentId = historySelection.value.latestReply.sessionId
      const current = historySessions.value.find(item => item.sessionId === currentId)
      historySelection.value = current && sessionRanking(current) === historyRanking(page)
        ? await request(`/api/agent/sessions/${encodeURIComponent(currentId)}?${new URLSearchParams({ userId })}`)
        : null
    }
  } catch (cause) {
    historyLoaded.value = false
    error.value = errorMessage(cause)
  } finally {
    historyBusy.value = false
  }
}

async function restoreChat(page) {
  historyBusy.value = true
  try {
    await loadHistory()
    const mode = page === 'baseline' ? 'baseline' : 'model'
    const match = historySessions.value.find(item => sessionRanking(item) === mode)
    if (match) {
      const history = await request(`/api/agent/sessions/${encodeURIComponent(match.sessionId)}?${new URLSearchParams({ userId })}`)
      applyConversation(history.latestReply, history.messages)
      rememberMode(sessionId.value, page)
    } else if (activePage.value === page) {
      historyBusy.value = false
      await createSession()
    }
    if (activePage.value === page) chatPages[page] = conversationSnapshot()
  } catch (cause) {
    historyLoaded.value = false
    error.value = errorMessage(cause)
  } finally {
    historyBusy.value = false
  }
}

async function openHotelDetails(hotelId, returnPage) {
  if (detailLoading.value) return
  detailLoading.value = true
  error.value = ''
  try {
    hotelDetail.value = await request(`/api/hotels/${hotelId}`)
    reviewPage.value = 1
    detailReturnPage.value = returnPage
    activePage.value = 'hotel-detail'
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    detailLoading.value = false
  }
}

function changeReviewPage(page) {
  reviewPage.value = Math.min(Math.max(page, 1), reviewPageCount.value)
}

function closeHotelDetails() {
  activePage.value = detailReturnPage.value
  error.value = ''
}

async function searchHotels() {
  if (homeLoading.value) return
  if (!homeCity.value.trim() || !checkIn.value || !checkOut.value) {
    error.value = t('requiredFields')
    return
  }
  if (checkOut.value <= checkIn.value) {
    error.value = t('invalidDateRange')
    return
  }

  homeLoading.value = true
  error.value = ''
  homeSearched.value = true
  try {
    const params = new URLSearchParams({
      city: cityApiValue(homeCity.value),
      checkIn: checkIn.value,
      checkOut: checkOut.value,
    })
    hotelResults.value = await request(`/api/hotels?${params}`)
  } catch (cause) {
    hotelResults.value = []
    error.value = errorMessage(cause)
  } finally {
    homeLoading.value = false
  }
}

function appendObservation(item) {
  const key = `${item.toolName}\n${item.status}\n${item.summary}`
  if (observations.value.some(existing => `${existing.toolName}\n${existing.status}\n${existing.summary}` === key)) return
  observations.value.push({ toolName: item.toolName, status: item.status, summary: item.summary })
}

function parseServerEvent(block) {
  let name = 'message'
  const data = []
  for (const line of block.split('\n')) {
    if (line.startsWith('event:')) name = line.slice(6).trim()
    else if (line.startsWith('data:')) data.push(line.slice(5).replace(/^ /, ''))
  }
  if (!data.length) return null
  return { name, data: JSON.parse(data.join('\n')) }
}

async function readServerEvents(response, onEvent) {
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      const event = parseServerEvent(buffer.slice(0, boundary))
      buffer = buffer.slice(boundary + 2)
      if (event) onEvent(event)
      boundary = buffer.indexOf('\n\n')
    }
  }
  if (buffer.trim()) {
    const event = parseServerEvent(buffer)
    if (event) onEvent(event)
  }
}

async function sendMessage() {
  const text = draft.value.trim()
  if (!text || sessionBusy.value || !sessionId.value) return

  messages.value.push({ role: 'user', text })
  draft.value = ''
  loading.value = true
  error.value = ''
  observations.value = []
  let replied = false
  try {
    const response = await fetch(`/api/agent/sessions/${sessionId.value}/messages/stream`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream' },
      body: JSON.stringify({
        userId,
        text,
        ...(activePage.value === 'baseline' ? { ranking: 'baseline' } : {}),
      }),
    })
    if (!response.ok) {
      const body = await response.json().catch(() => ({}))
      throw new Error(body.message || (response.status === 504 ? t('timeoutError') : `请求失败（${response.status}）`))
    }
    let reply = null
    await readServerEvents(response, (event) => {
      if (event.name === 'observation') {
        if (event.data.requirements) requirements.value = event.data.requirements
        appendObservation(event.data)
      } else if (event.name === 'reply') {
        reply = event.data
      } else if (event.name === 'error') {
        throw new Error(event.data.message || t('genericError'))
      }
    })
    if (!reply) throw new Error(t('genericError'))
    state.value = reply.state
    requirements.value = reply.requirements
    recommendations.value = reply.recommendations || []
    for (const item of reply.observations || []) appendObservation(item)
    evaluation.value = reply.evaluation || null
    messages.value.push({
      role: 'agent',
      text: reply.message,
      durationMillis: reply.durationMillis,
      hotelCards: reply.hotelCards || [],
      appliedRelaxations: reply.requirements?.appliedRelaxations || [],
    })
    replied = true
    await loadHistory()
  } catch (cause) {
    if (!replied) {
      messages.value.pop()
      draft.value = text
      try {
        const history = await request(`/api/agent/sessions/${encodeURIComponent(sessionId.value)}?${new URLSearchParams({ userId })}`)
        evaluation.value = history.latestReply.evaluation || null
      } catch (refreshCause) {
        evaluation.value = null
        error.value = `${errorMessage(cause)}；评估结果刷新失败：${errorMessage(refreshCause)}`
        return
      }
    }
    error.value = errorMessage(cause)
  } finally {
    loading.value = false
  }
}

async function submitFeedback(hotelId) {
  if (sessionBusy.value) return
  const entry = feedback.value[hotelId] || {}
  if (!entry.comment?.trim()) {
    error.value = t('reviewRequired')
    return
  }
  feedbackBusy.value = true
  try {
    await request(`/api/agent/sessions/${sessionId.value}/feedback`, {
      method: 'POST',
      body: JSON.stringify({
        userId,
        hotelId,
        rating: Number(entry.rating || 5),
        comment: entry.comment.trim(),
      }),
    })
    showFeedback.value = null
    feedback.value[hotelId] = { rating: 5, comment: '' }
    messages.value.push({ role: 'agent', text: '感谢反馈！评价已保存，并可用于改进此演示用户后续收到的推荐。' })
    error.value = ''
    await loadHistory()
  } catch (cause) {
    error.value = errorMessage(cause)
  } finally {
    feedbackBusy.value = false
  }
}

function submitOnEnter(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    sendMessage()
  }
}

function openDatePicker(which) {
  const input = which === 'checkIn' ? checkInPicker.value : checkOutPicker.value
  if (typeof input.showPicker === 'function') {
    input.showPicker()
  } else {
    input.click()
  }
}

function nextDate(date) {
  const next = new Date(`${date}T00:00:00Z`)
  next.setUTCDate(next.getUTCDate() + 1)
  return next.toISOString().slice(0, 10)
}

function initializeCheckOut() {
  if (checkIn.value) checkOut.value = nextDate(checkIn.value)
}

</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <a class="brand" href="#" :aria-label="t('home')" @click.prevent="openPage('home')">
        <span class="brand-mark">住</span>
        <span>{{ t('brand') }}</span>
      </a>
      <p class="sidebar-label">{{ t('discover') }}</p>
      <nav class="sidebar-nav" :aria-label="t('discover')">
        <button :class="{ active: activePage === 'home' }" type="button" :disabled="sessionBusy" @click="openPage('home')">
          <span class="nav-icon" aria-hidden="true">⌂</span>
          <span>{{ t('home') }}</span>
        </button>
        <button :class="{ active: activePage === 'recommendation' }" type="button" :disabled="sessionBusy" @click="openPage('recommendation')">
          <span class="nav-icon sparkle-icon" aria-hidden="true">✳</span>
          <span>{{ t('recommendationNav') }}</span>
          <span class="nav-badge">AI</span>
        </button>
        <button :class="{ active: activePage === 'baseline' }" type="button" :disabled="sessionBusy" @click="openPage('baseline')">
          <span class="nav-icon" aria-hidden="true">∑</span>
          <span>{{ t('baselineNav') }}</span>
          <span class="nav-badge">{{ language === 'zh' ? '公式' : 'Rule' }}</span>
        </button>
        <button :class="{ active: activePage === 'baseline-history' }" type="button" :disabled="sessionBusy" @click="openPage('baseline-history')">
          <span class="nav-icon" aria-hidden="true">◷</span>
          <span>{{ t('baselineHistoryTitle') }}</span>
        </button>
        <button :class="{ active: activePage === 'history' }" type="button" :disabled="sessionBusy" @click="openPage('history')">
          <span class="nav-icon" aria-hidden="true">◷</span>
          <span>{{ t('historyTitle') }}</span>
        </button>
      </nav>
      <div class="sidebar-footer">
        <span class="status-dot"></span>
        <span>{{ t('staticDataset') }}</span>
      </div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div class="breadcrumb">{{ t('pageTitle') }} <span>/</span> {{ breadcrumbLabel }}</div>
        <div class="topbar-meta">
          <span class="status-dot"></span>
          <span>{{ t('tagline') }}</span>
          <button type="button" class="language-switch" :aria-label="t('switchLanguage')"
            @click="setLanguage(language === 'zh' ? 'en' : 'zh')">{{ language === 'zh' ? 'English' : '中文' }}</button>
        </div>
      </header>
      <div class="translation-status" role="status">
        <span v-if="translationState.pending">{{ t('translationLoading') }} ({{ translationState.pending }})</span>
        <span v-if="translationState.failed">{{ t('translationFailed') }}
          <button type="button" @click="retryTranslations">{{ t('retryTranslation') }}</button>
        </span>
        <span>{{ t('machineTranslationNote') }}</span>
      </div>

      <section v-if="activePage === 'home'" class="home-page">
        <section class="hero">
          <p class="eyebrow">{{ t('homeEyebrow') }}</p>
          <h1>{{ t('homeTitle') }}<br /><em>{{ t('homeTitleEmphasis') }}</em></h1>
          <p class="hero-copy">{{ t('homeDescription') }}</p>
        </section>

        <form class="hotel-search-form" @submit.prevent="searchHotels">
          <label class="search-field city-field">
            <span>{{ t('destination') }}</span>
            <input v-model="homeCity" list="hotel-cities" :placeholder="t('destinationPlaceholder')" required />
            <datalist id="hotel-cities">
              <option value="杭州市" />
            </datalist>
          </label>
          <div class="search-field">
            <span id="check-in-label">{{ t('checkIn') }}</span>
            <button class="date-display" :class="{ placeholder: !checkIn }" type="button" aria-labelledby="check-in-label" @click="openDatePicker('checkIn')">
              {{ checkIn || t('chooseDate') }}<span aria-hidden="true">▣</span>
            </button>
            <input ref="checkInPicker" v-model="checkIn" class="native-date-picker" type="date" tabindex="-1" aria-hidden="true" @change="initializeCheckOut" />
          </div>
          <div class="search-field">
            <span id="check-out-label">{{ t('checkOut') }}</span>
            <button class="date-display" :class="{ placeholder: !checkOut }" type="button" aria-labelledby="check-out-label" @click="openDatePicker('checkOut')">
              {{ checkOut || t('chooseDate') }}<span aria-hidden="true">▣</span>
            </button>
            <input ref="checkOutPicker" v-model="checkOut" class="native-date-picker" type="date" :min="checkIn ? nextDate(checkIn) : undefined" tabindex="-1" aria-hidden="true" />
          </div>
          <button class="search-button" type="submit" :disabled="homeLoading">
            <span aria-hidden="true">⌕</span>
            {{ homeLoading ? t('searching') : t('search') }}
          </button>
        </form>

        <div v-if="error" class="error-banner home-error" role="alert"><LocalText :text="error" /></div>

        <section v-if="homeSearched" class="hotel-results">
          <div class="results-heading home-results-heading">
            <div>
              <p class="eyebrow">{{ t('searchResults') }}</p>
              <h2><LocalText :text="cityLabel(homeCity)" />{{ t('hotelsIn') }}</h2>
            </div>
            <span class="result-count">
              {{ hotelResults.length }} {{ t('hotels') }}
            </span>
          </div>

          <div v-if="homeLoading" class="home-empty-state">{{ t('searchingRooms') }}</div>
          <div v-else-if="!hotelResults.length" class="home-empty-state">
            {{ t('noHotels') }}
          </div>

          <article v-for="hotel in hotelResults" :key="hotel.id" class="browse-hotel-card">
            <div class="hotel-thumb">
              <img v-if="hotel.image" :src="hotel.image" :alt="hotel.name" />
              <span v-else>{{ t('unknown') }}</span>
            </div>
            <div class="browse-hotel-info">
              <div class="browse-hotel-title">
                <div>
                  <h3><LocalText :text="hotel.name" /></h3>
                  <p class="hotel-location"><LocalText :text="hotel.address" /> · <LocalText :text="cityLabel(hotel.city)" /></p>
                </div>
                <span class="rating-chip">★ {{ hotel.rating == null ? t('unknown') : hotel.rating.toFixed(1) }} {{ t('rating') }}</span>
              </div>
              <div class="browse-hotel-bottom">
                <div class="browse-amenities">
                  <span v-for="amenity in (hotel.amenities || '').split(',').filter(Boolean).slice(0, 3)" :key="amenity"><LocalText :text="amenityLabel(amenity)" /></span>
                </div>
                <div class="browse-price"><strong>{{ hotel.pricePerNight ?? t('unknown') }}</strong><span>{{ t('perNight') }}</span></div>
              </div>
              <button class="feedback-link" type="button" @click="openHotelDetails(hotel.id, 'home')">
                {{ t('viewRooms') }}
                <span aria-hidden="true">↗</span>
              </button>
            </div>
          </article>
        </section>
        <section v-else class="home-prompt">
          <span class="home-prompt-icon" aria-hidden="true">⌖</span>
          <div>
            <h2>{{ t('homePrompt') }}</h2>
            <p>{{ t('homePromptDescription') }}</p>
          </div>
        </section>
      </section>

      <section v-else-if="activePage === 'hotel-detail'" class="hotel-detail-page">
        <button type="button" class="back-button" @click="closeHotelDetails">← {{ t('back') }}</button>
        <div v-if="hotelDetail" class="hotel-detail-content">
          <section class="hotel-detail-heading">
            <img v-if="hotelDetail.hotel.image" :src="hotelDetail.hotel.image" :alt="hotelDetail.hotel.name" />
            <div>
              <p class="eyebrow">{{ t('detailSubtitle') }}</p>
              <h1><LocalText :text="hotelDetail.hotel.name" /></h1>
              <p class="hotel-location"><LocalText :text="hotelDetail.hotel.address" /> · <LocalText :text="cityLabel(hotelDetail.hotel.city)" /></p>
            </div>
          </section>
          <section class="detail-section">
            <h2>{{ t('details') }}</h2>
            <dl class="detail-grid">
              <div v-for="field in hotelFields(hotelDetail)" :key="field[0]">
                <dt>{{ field[0] }}</dt><dd><LocalText :text="field[1]" /></dd>
              </div>
            </dl>
          </section>
          <section class="detail-section">
            <h2>{{ t('roomOptions') }}</h2>
            <p v-if="!hotelDetail.roomOffers?.length">{{ t('noRoomInfo') }}</p>
            <article v-for="room in hotelDetail.roomOffers" :key="room.id" class="detail-record">
              <h3><LocalText :text="room.roomName || t('unknown')" /></h3>
              <dl class="detail-grid">
                <div v-for="field in roomFields(room)" :key="field[0]">
                  <dt>{{ field[0] }}</dt><dd><LocalText :text="field[1]" /></dd>
                </div>
              </dl>
            </article>
          </section>
          <section class="detail-section">
            <h2>{{ t('reviews') }}</h2>
            <p v-if="!hotelDetail.reviews?.length">{{ t('noReviews') }}</p>
            <article v-for="(review, index) in paginatedReviews" :key="review.reviewId || `${reviewPage}-${index}`" class="detail-record">
              <dl class="detail-grid">
                <div v-for="field in reviewFields(review)" :key="field[0]">
                  <dt>{{ field[0] }}</dt><dd><LocalText :text="field[1]" /></dd>
                </div>
              </dl>
            </article>
            <nav v-if="reviewPageCount > 1" class="review-pagination" :aria-label="t('reviewPagination')">
              <button type="button" :disabled="reviewPage === 1" @click="changeReviewPage(reviewPage - 1)">{{ t('previousPage') }}</button>
              <span>{{ t('page') }} {{ reviewPage }} / {{ reviewPageCount }} {{ t('pageSuffix') }}</span>
              <button type="button" :disabled="reviewPage === reviewPageCount" @click="changeReviewPage(reviewPage + 1)">{{ t('nextPage') }}</button>
            </nav>
          </section>
        </div>
      </section>

      <section v-else-if="activePage === 'history' || activePage === 'baseline-history'" class="history-page">
        <div v-if="error" class="error-banner" role="alert"><LocalText :text="error" /></div>
        <section class="history-workspace" :aria-label="historyPageTitle">
          <aside class="history-panel">
            <div class="history-heading">
              <h2>{{ historyPageTitle }}</h2>
            </div>
            <p v-if="historyBusy" class="history-empty" role="status">{{ t('historyLoading') }}</p>
            <p v-else-if="historyLoaded && !visibleHistorySessions.length" class="history-empty">{{ t('noHistory') }}</p>
            <ul v-if="visibleHistorySessions.length" class="history-list">
              <li v-for="item in visibleHistorySessions" :key="item.sessionId" class="history-item" :class="{ active: historySelection?.latestReply.sessionId === item.sessionId }">
                <button type="button" class="history-select" :disabled="sessionBusy" :aria-current="historySelection?.latestReply.sessionId === item.sessionId ? 'true' : undefined" @click="selectHistory(item.sessionId)">
                  <span><LocalText :text="item.title || t('untitledSession')" /></span>
                  <time>{{ item.updatedAt.replace('T', ' ').slice(0, 16) }}</time>
                </button>
                <button type="button" class="history-delete" :disabled="sessionBusy" :aria-label="`${t('deleteSession')}: ${item.title || t('untitledSession')}`" @click="deleteSession(item.sessionId)">×</button>
              </li>
            </ul>
          </aside>
          <div class="history-details">
            <div class="history-heading">
              <h2>{{ t('historyDetail') }}</h2>
              <button v-if="historySelection" type="button" class="new-session-button" :disabled="sessionBusy" @click="continueConversation">
                {{ t('continueConversation') }}
              </button>
            </div>
            <p v-if="!historySelection" class="history-empty">{{ t('selectHistory') }}</p>
            <template v-else>
              <span class="state-chip history-state"><LocalText :text="stateLabel(historySelection.latestReply.state)" /></span>
              <div class="history-messages" aria-live="polite">
                <article v-for="message in historySelection.messages" :key="message.id" class="message" :class="message.role">
                  <div class="message-avatar">{{ message.role === 'agent' ? 'S' : 'Y' }}</div>
                  <div class="message-body">
                    <p><LocalText :text="message.text" /></p>
                    <span v-if="message.role === 'agent' && message.durationMillis != null" class="message-duration">
                      {{ t('replyDuration') }}：{{ message.durationMillis }} {{ t('milliseconds') }}
                    </span>
                    <div v-if="message.hotelCards?.length" class="message-hotel-cards">
                      <button
                        v-for="(card, index) in message.hotelCards"
                        :key="card.hotelId"
                        type="button"
                        class="message-hotel-card"
                        :aria-label="`${card.name}，${t('viewRooms')}`"
                        @click="openHotelDetails(card.hotelId, activePage)"
                      >
                        <span class="message-card-image">
                          <img v-if="card.image" :src="card.image" :alt="card.name" />
                          <span v-else aria-hidden="true">住</span>
                        </span>
                        <span class="message-card-content">
                          <span class="message-card-overline">
                            {{ t('recommendation') }} 0{{ index + 1 }}
                            <span>{{ card.score }} {{ t('matchScore') }}</span>
                          </span>
                          <strong><LocalText :text="card.name" /></strong>
                          <span class="message-card-location"><LocalText :text="cityLabel(card.city)" /> · <LocalText :text="card.address || t('unknown')" /></span>
                          <span class="message-card-price">
                            <LocalText :text="card.roomName || t('unknown')" /> · {{ card.pricePerNight ?? t('unknown') }}{{ card.pricePerNight == null ? '' : t('perNight') }}
                          </span>
                          <span v-if="card.reasons?.length" class="message-card-evidence">
                            {{ t('selectionReasons') }}：<LocalText :text="card.reasons.join('；')" />
                          </span>
                          <span v-if="card.satisfiedRequiredConditions?.length" class="message-card-evidence">
                            {{ t('requiredSatisfied') }}：<LocalText :text="card.satisfiedRequiredConditions.join('；')" />
                          </span>
                          <span v-if="card.satisfiedPreferences?.length" class="message-card-evidence">
                            {{ t('preferenceSatisfied') }}：<LocalText :text="card.satisfiedPreferences.join('；')" />
                          </span>
                          <span v-if="card.unmetPreferences?.length" class="message-card-evidence">
                            {{ t('preferenceUnmet') }}：<LocalText :text="card.unmetPreferences.join('；')" />
                          </span>
                          <span v-if="card.unknownPreferences?.length" class="message-card-evidence">
                            {{ t('preferenceUnknown') }}：<LocalText :text="card.unknownPreferences.join('；')" />
                          </span>
                        </span>
                      </button>
                    </div>
                    <div v-if="message.appliedRelaxations?.length" class="message-relaxations">
                      <strong>{{ t('appliedConditions') }}</strong>
                      <span v-for="(relaxation, index) in message.appliedRelaxations" :key="`${relaxation.condition}-${index}`">
                        <LocalText :text="relaxationLabel(relaxation.condition)" />：<LocalText :text="relaxation.beforeValue" /> → <LocalText :text="relaxation.afterValue" />
                      </span>
                    </div>
                  </div>
                </article>
              </div>
              <div v-if="historySelection.latestReply.observations?.length || historySelection.latestReply.evaluation" class="observations">
                <p class="eyebrow">{{ t('observations') }}</p>
                <div v-for="item in historySelection.latestReply.observations" :key="`${item.toolName}-${item.status}`" class="observation" :class="{ 'visited-nodes': item.toolName === 'visited_nodes' }">
                  <span class="observation-indicator" :class="item.status.toLowerCase()"></span>
                  <strong v-if="item.toolName === 'visited_nodes'">{{ toolLabel(item.toolName) }}</strong>
                  <strong v-else><LocalText :text="toolLabel(item.toolName)" /> · <LocalText :text="statusLabel(item.status)" /></strong>
                  <span v-if="item.toolName === 'visited_nodes'">{{ visitedNodePath(item.summary) }}</span>
                  <span v-else-if="item.toolName === 'requirement_analysis'" class="observation-analysis">
                    <LocalText :text="item.summary" />
                    <span v-if="structuredRequirements(historySelection.latestReply.requirements).length" class="observation-parameters">
                      <span v-for="parameter in structuredRequirements(historySelection.latestReply.requirements)" :key="parameter.label">
                        <em>{{ parameter.label }}</em>
                        <LocalText :text="parameter.value" />
                      </span>
                    </span>
                  </span>
                  <LocalText v-else :text="item.summary" />
                </div>
                <EvaluationPanel v-if="historySelection.latestReply.evaluation" :evaluation="historySelection.latestReply.evaluation" :t="t" />
              </div>
              <div v-if="historySelection.latestReply.requirements" class="requirements-note">
                <p class="eyebrow">{{ t('currentSearch') }}</p>
                <span v-if="historySelection.latestReply.requirements.city"><LocalText :text="cityLabel(historySelection.latestReply.requirements.city)" /></span>
                <span v-if="historySelection.latestReply.requirements.checkIn || historySelection.latestReply.requirements.checkOut">{{ historySelection.latestReply.requirements.checkIn || '—' }} → {{ historySelection.latestReply.requirements.checkOut || '—' }}</span>
                <span v-if="historySelection.latestReply.requirements.maxPricePerNight">{{ t('maxPerNight') }} {{ historySelection.latestReply.requirements.maxPricePerNight }}{{ t('perNight') }}</span>
              </div>
            </template>
          </div>
        </section>
      </section>

      <section v-else class="recommendation-page">
        <section class="hero recommendation-hero">
          <p class="hero-copy">{{ activePage === 'baseline' ? t('baselineDescription') : t('recommendDescription') }}</p>
          <button type="button" class="new-session-button" :disabled="sessionBusy" @click="createSession">
            + {{ t('newSession') }}
          </button>
        </section>

        <section class="workspace" :aria-label="t('assistantLabel')">
      <div class="chat-column">
        <div class="panel-heading">
          <div>
            <p class="eyebrow">{{ t('companion') }}</p>
            <h2>{{ t('chatTitle') }}</h2>
          </div>
          <span class="state-chip">{{ stateLabel(state) }}</span>
        </div>

        <div class="conversation" aria-live="polite">
          <article
            v-for="(message, index) in messages"
            :key="`${message.role}-${index}`"
            class="message"
            :class="message.role"
          >
            <div class="message-avatar">{{ message.role === 'agent' ? 'S' : 'Y' }}</div>
            <div class="message-body">
              <p><LocalText :text="message.text" /></p>
              <span v-if="message.role === 'agent' && message.durationMillis != null" class="message-duration">
                {{ t('replyDuration') }}：{{ message.durationMillis }} {{ t('milliseconds') }}
              </span>
              <div v-if="message.hotelCards?.length" class="message-hotel-cards">
                <button
                  v-for="(card, index) in message.hotelCards"
                  :key="card.hotelId"
                  type="button"
                  class="message-hotel-card"
                  :aria-label="`${card.name}，${t('viewRooms')}`"
                  @click="openHotelDetails(card.hotelId, activePage)"
                >
                  <span class="message-card-image">
                    <img v-if="card.image" :src="card.image" :alt="card.name" />
                    <span v-else aria-hidden="true">住</span>
                  </span>
                  <span class="message-card-content">
                    <span class="message-card-overline">
                      {{ t('recommendation') }} 0{{ index + 1 }}
                      <span>{{ card.score }} {{ t('matchScore') }}</span>
                    </span>
                    <strong><LocalText :text="card.name" /></strong>
                    <span class="message-card-location"><LocalText :text="cityLabel(card.city)" /> · <LocalText :text="card.address || t('unknown')" /></span>
                    <span class="message-card-price">
                      <LocalText :text="card.roomName || t('unknown')" /> · {{ card.pricePerNight ?? t('unknown') }}{{ card.pricePerNight == null ? '' : t('perNight') }}
                    </span>
                    <span v-if="card.reasons?.length" class="message-card-evidence">
                      {{ t('selectionReasons') }}：<LocalText :text="card.reasons.join('；')" />
                    </span>
                    <span v-if="card.satisfiedRequiredConditions?.length" class="message-card-evidence">
                      {{ t('requiredSatisfied') }}：<LocalText :text="card.satisfiedRequiredConditions.join('；')" />
                    </span>
                    <span v-if="card.satisfiedPreferences?.length" class="message-card-evidence">
                      {{ t('preferenceSatisfied') }}：<LocalText :text="card.satisfiedPreferences.join('；')" />
                    </span>
                    <span v-if="card.unmetPreferences?.length" class="message-card-evidence">
                      {{ t('preferenceUnmet') }}：<LocalText :text="card.unmetPreferences.join('；')" />
                    </span>
                    <span v-if="card.unknownPreferences?.length" class="message-card-evidence">
                      {{ t('preferenceUnknown') }}：<LocalText :text="card.unknownPreferences.join('；')" />
                    </span>
                  </span>
                </button>
              </div>
              <div v-if="message.appliedRelaxations?.length" class="message-relaxations">
                <strong>{{ t('appliedConditions') }}</strong>
                <span v-for="(relaxation, index) in message.appliedRelaxations" :key="`${relaxation.condition}-${index}`">
                  <LocalText :text="relaxationLabel(relaxation.condition)" />：<LocalText :text="relaxation.beforeValue" /> → <LocalText :text="relaxation.afterValue" />
                </span>
              </div>
            </div>
          </article>
          <div v-if="loading" class="thinking"><span></span><span></span><span></span> {{ t('loading') }}</div>
          <div v-if="error" class="error-banner" role="alert"><LocalText :text="error" /></div>
        </div>

        <form class="composer" @submit.prevent="sendMessage">
          <label class="sr-only" for="request">{{ t('describeNeeds') }}</label>
          <textarea
            id="request"
            v-model="draft"
            rows="2"
            :placeholder="t('example')"
            :disabled="sessionBusy || !sessionId"
            @keydown="submitOnEnter"
          ></textarea>
          <div class="composer-footer">
            <span>{{ t('dateHelp') }}</span>
            <button type="submit" :disabled="!canSend" :aria-label="t('sendNeeds')">
              <span>{{ loading ? t('searching') : t('send') }}</span>
              <span aria-hidden="true">↗</span>
            </button>
          </div>
        </form>

        <div v-if="observations.length || evaluation" class="observations">
          <p class="eyebrow">{{ t('observations') }}</p>
          <div v-for="item in observations" :key="`${item.toolName}-${item.status}`" class="observation" :class="{ 'visited-nodes': item.toolName === 'visited_nodes' }">
            <span class="observation-indicator" :class="item.status.toLowerCase()"></span>
            <strong v-if="item.toolName === 'visited_nodes'">{{ toolLabel(item.toolName) }}</strong>
            <strong v-else><LocalText :text="toolLabel(item.toolName)" /> · <LocalText :text="statusLabel(item.status)" /></strong>
            <span v-if="item.toolName === 'visited_nodes'">{{ visitedNodePath(item.summary) }}</span>
            <span v-else-if="item.toolName === 'requirement_analysis'" class="observation-analysis">
              <LocalText :text="item.summary" />
              <span v-if="structuredRequirements(requirements).length" class="observation-parameters">
                <span v-for="parameter in structuredRequirements(requirements)" :key="parameter.label">
                  <em>{{ parameter.label }}</em>
                  <LocalText :text="parameter.value" />
                </span>
              </span>
            </span>
            <LocalText v-else :text="item.summary" />
          </div>
          <EvaluationPanel v-if="evaluation" :evaluation="evaluation" :t="t" />
        </div>
      </div>

      <div class="results-column-wrap">
      <aside class="results-column" tabindex="0" aria-labelledby="recommendations-title">
        <div class="results-heading">
          <p class="eyebrow">{{ t('shortlist') }}</p>
          <h2 id="recommendations-title">{{ t('bestMatches') }}</h2>
          <p>{{ t('mustHaves') }}</p>
        </div>

        <div v-if="!recommendations.length" class="empty-state">
          <div class="empty-art" aria-hidden="true"><span></span><span></span><span></span></div>
          <p>{{ t('recommendationsPrompt') }}</p>
        </div>

        <article v-for="(hotel, index) in recommendations" :key="hotel.hotelId" class="hotel-card">
          <div class="hotel-card-top">
            <span class="match-index">{{ t('recommendation') }} 0{{ index + 1 }}</span>
            <span class="score-pill">{{ hotel.score }} {{ t('rating') }}</span>
          </div>
          <h3><LocalText :text="hotel.name" /></h3>
          <p class="hotel-location"><LocalText :text="hotel.address" /></p>
          <div class="hotel-stats">
            <div><strong>{{ hotel.rating == null ? t('unknown') : hotel.rating.toFixed(1) }}</strong><span>{{ t('hotelRating') }}</span></div>
            <div><strong>{{ hotel.pricePerNight ?? t('unknown') }}<small>{{ t('perNight') }}</small></strong><span>{{ t('sourcePrice') }}</span></div>
          </div>
          <ul class="reasons">
            <li v-for="reason in hotel.reasons" :key="reason"><LocalText :text="reason" /></li>
          </ul>
          <p v-if="recommendationEvidence.get(hotel.hotelId)?.satisfiedRequiredConditions?.length" class="card-evidence">
            {{ t('requiredSatisfied') }}：<LocalText :text="recommendationEvidence.get(hotel.hotelId).satisfiedRequiredConditions.join('；')" />
          </p>
          <p v-if="recommendationEvidence.get(hotel.hotelId)?.satisfiedPreferences?.length" class="card-evidence">
            {{ t('preferenceSatisfied') }}：<LocalText :text="recommendationEvidence.get(hotel.hotelId).satisfiedPreferences.join('；')" />
          </p>
          <div v-if="hotel.routes?.length" class="route-options">
            <h4>{{ t('route') }}</h4>
            <article v-for="route in hotel.routes" :key="`${route.transportMode}-${route.hotelId}`">
              <strong><LocalText :text="routeModeLabel(route.transportMode)" /></strong>
              <span>{{ routeDistance(route.distanceMeters) }} · {{ routeDuration(route.durationSeconds) }}</span>
              <ol v-if="route.routeSteps?.length">
                <li v-for="(step, index) in route.routeSteps" :key="index"><LocalText :text="step" /></li>
              </ol>
            </article>
          </div>
          <p v-else-if="observations.some(item => item.toolName === 'distance_calculation' && item.status === 'UNAVAILABLE')" class="route-unavailable">{{ t('routeUnavailable') }}</p>
          <button class="feedback-link" type="button" @click="openHotelDetails(hotel.hotelId, activePage)">
            {{ t('viewRooms') }}
            <span aria-hidden="true">↗</span>
          </button>
          <div v-if="showFeedback === hotel.hotelId" class="feedback-form">
            <label :for="`rating-${hotel.hotelId}`">{{ t('yourRating') }}</label>
            <select :id="`rating-${hotel.hotelId}`" v-model="feedback[hotel.hotelId].rating">
              <option v-for="rating in [5, 4, 3, 2, 1]" :key="rating" :value="rating">{{ rating }} / 5</option>
            </select>
            <label :for="`comment-${hotel.hotelId}`">{{ t('shareExperience') }}</label>
            <textarea :id="`comment-${hotel.hotelId}`" v-model="feedback[hotel.hotelId].comment" rows="2"></textarea>
            <button class="feedback-submit" type="button" :disabled="sessionBusy" @click="submitFeedback(hotel.hotelId)">{{ t('saveReview') }}</button>
          </div>
          <button
            v-else
            class="feedback-link"
            type="button"
            @click="showFeedback = hotel.hotelId; feedback[hotel.hotelId] = { rating: 5, comment: '' }"
          >{{ t('writeReview') }} <span aria-hidden="true">↗</span></button>
        </article>

        <div v-if="requirements" class="requirements-note">
          <p class="eyebrow">{{ t('currentSearch') }}</p>
          <span><LocalText :text="cityLabel(requirements.city)" /> · {{ requirements.checkIn }} → {{ requirements.checkOut }}</span>
          <span v-if="requirements.maxPricePerNight">{{ t('maxPerNight') }} {{ requirements.maxPricePerNight }}{{ t('perNight') }}</span>
        </div>
      </aside>
      </div>
        </section>

        <footer><span>{{ t('brand') }}</span><span>{{ t('footer') }}</span></footer>
      </section>
    </main>
  </div>
</template>
