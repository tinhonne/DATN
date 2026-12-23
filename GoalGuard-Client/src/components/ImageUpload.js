import { IMAGE_ACCEPT } from '../utils/imageUpload';
import React from 'react';
import uploadFileApi from '../apis/uploadFileApi';

// Ant Design controls the URL. The browser controls the native file input.
export default function ImageUpload({ id, onChange, setLoading }) {
    const upload = async event => {
        const input = event.target;
        const file = input.files?.[0];
        if (!file) return;
        input.disabled = true;
        setLoading(true);
        try {
            const url = await uploadFileApi.uploadFile(file);
            if (!url) input.value = '';
            else onChange(url);
        } finally {
            input.disabled = false;
            setLoading(false);
        }
    };

    return <input id={id} type="file" accept={IMAGE_ACCEPT} onChange={upload} />;
}
