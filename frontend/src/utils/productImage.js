// 상품 id → 상품 일러스트 경로. 초기 데이터(BaseInitData) 순서와 같은 id 1~4.
// 관리자가 새로 등록한 상품처럼 이미지가 없으면 기본 이미지를 쓴다.
const IMAGES = {
    1: '/images/products/colombia.svg',
    2: '/images/products/brazil.svg',
    3: '/images/products/ethiopia.svg',
    4: '/images/products/guatemala.svg',
}

export function productImage(id) {
    return IMAGES[id] ?? '/images/products/default.svg'
}
