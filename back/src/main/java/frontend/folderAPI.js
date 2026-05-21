import axios from 'axios';

export const createFolder = async (folderName, parentId = 0) => {
    try {
        // 从本地存储获取token
        const token = localStorage.getItem('token');

        if (!token) {
            // 没有token，跳转到登录页
            window.location.href = '/login';
            throw new Error('请先登录');
        }

        // 发送POST请求创建文件夹
        const response = await axios.post(
            '/api/folders',
            {
                folderName: folderName,
                parentId: parentId
            },
            {
                headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
                }
            }
        );
        return response.data;
    } catch (error) {
        // 处理错误信息
        const errorMsg = error.response?.data || '创建文件夹失败，请稍后重试';
        console.error('创建文件夹错误:', errorMsg);
        throw new Error(errorMsg);
    }
};
