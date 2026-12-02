import axios from 'axios'

const client = axios.create({
    // 로컬은 Vite 프록시를 거치고, 배포 환경은 VITE_API_BASE_URL(백엔드 주소)로 바로 요청한다.
    baseURL: `${import.meta.env.VITE_API_BASE_URL ?? ''}/api`,
    headers: { 'Content-Type': 'application/json' },
})

client.interceptors.response.use(
    (response) => response,
    (error) => {
        const message = error.response?.data?.message ?? '서버와 연결할 수 없습니다.'
        return Promise.reject(new Error(message))
    },
)

export default client