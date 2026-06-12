export const timeFix = () => {
  const time = new Date();
  const hour = time.getHours();
  // eslint-disable-next-line no-nested-ternary
  return hour < 8 ? '早上好' : hour <= 11 ? '上午好' : hour <= 13 ? '中午好' : hour < 18 ? '下午好' : '晚上好';
};
export const welcome = () => {
  const arr = [
    '昨夜雨疏风骤，浓睡不消残酒。',
    '纵使黑云蔽日，我也要燃烧天空，带你找到回家的路。',
    '生为人杰，死亦鬼雄，我辈修士，何惜一战！',
    '迎着风，拥抱彩虹！',
    '千里之行，始于足下。',
    '纵然身朽去，心美亦永恒。',
    '停留是刹那，转身即天涯。',
    '本来阴郁的一天，似乎看到一缕阳光破云而出。',
    '仰天大笑出门去，我辈岂是蓬蒿人。',
    '君埋泉下泥销骨，我寄人间雪满头。',
    '旅程总有一天会迎来终点，不必匆忙。',
  ];
  const index = Math.floor(Math.random() * arr.length);
  return arr[index];
};
export const desensitizationMobile = (mobile: string) => {
  if (mobile === undefined || mobile === '') {
    return '';
  }
  // 定义手机号正则表达式
  const reg = /^(1[3-9][0-9])\d{4}(\d{4}$)/;
  // 将手机号中间4位用*号进行显示
  return mobile.replace(reg, '$1****$2');
};

export const desensitizationEmail = (email: string) => {
  const array = email.split('@');
  let email1 = array[0];
  const avg = email1.length / 2;
  email1 = email1.substring(0, email1.length - avg);
  const email2 = array[1];
  return `${email1}***@${email2}`;
};

export default {
  timeFix,
  welcome,
};
