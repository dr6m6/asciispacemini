#include <jni.h>
#include "render.h"

JNIEXPORT jint JNICALL Java_dev_dr6m6_asciispacemini_Renderer_cacheSize(JNIEnv *env,jclass cls) {
    return sizeof(struct frame_cache);
}

// The desktop engine uses shared scratch arrays. Java serializes this entry
// point and owns a separate output buffer and overlay cache for every surface.
JNIEXPORT jint JNICALL Java_dev_dr6m6_asciispacemini_Renderer_render(
    JNIEnv *env,jclass cls,jintArray pixels,jint w,jint h,jobject buffer,
    jboolean reset,jstring config,jbyteArray gray,jint pw,jint ph,
    jdouble motion,jdouble fall,jdouble utc,jdouble slide_time,jint from,jint to) {
    if(w<1 || h<1 || w>3000 || h>3000 || (*env)->GetArrayLength(env,pixels)!=w*h ||
       (*env)->GetDirectBufferCapacity(env,buffer)!=sizeof(struct frame_cache)) return -1;
    struct frame_cache *cache=(*env)->GetDirectBufferAddress(env,buffer);
    if(!cache) return -1;
    const char *line=(*env)->GetStringUTFChars(env,config,NULL);
    if(!line) return -1;
    int ok=parse(line);
    (*env)->ReleaseStringUTFChars(env,config,line);
    if(!ok) return -1;
    if(reset) cache->valid=0;
    if(scene.shape==6 && (!cache->valid || moving_backdrop())) {
        if(pw<1 || ph<1 || pw>1440 || ph>1440 || !gray || (*env)->GetArrayLength(env,gray)!=pw*ph)
            return -1;
        picture.w=pw;
        picture.h=ph;
        (*env)->GetByteArrayRegion(env,gray,0,pw*ph,(jbyte *)picture.gray);
        if((*env)->ExceptionCheck(env)) return -1;
    }
    scene.motion_offset=motion;
    scene.snow_offset=fall;
    int sliding=set_slide(slide_time,from,to);
    if(sliding) cache->valid=0;
    jint *dst=(*env)->GetIntArrayElements(env,pixels,NULL);
    if(!dst) return -1;
    draw_at((uint32_t *)dst,w,h,0,cache,scene.shape==JUPITER ? (int64_t)utc : 0);
    if(sliding) cache->valid=0;
    for(int i=0;i<w*h;i++) dst[i]|=0xff000000u;
    (*env)->ReleaseIntArrayElements(env,pixels,dst,0);
    return sliding ? SLIDE_FPS : animated() ? frame_rate() : 0;
}
