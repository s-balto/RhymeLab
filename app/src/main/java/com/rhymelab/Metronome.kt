package com.rhymelab
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.*
class Metronome {
 @Volatile var bpm=90
 @Volatile var beats=4
 @Volatile var division=1
 @Volatile var volume=0.75f
 @Volatile private var running=false
 private var worker:Thread?=null
 @Synchronized fun start(){if(running||worker?.isAlive==true)return;running=true;worker=Thread{val rate=44100;val track=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(maxOf(AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT),4096)).setTransferMode(AudioTrack.MODE_STREAM).build();try{track.play();var pos=0;var index=0;while(running){val n=(rate*60.0/bpm/division).roundToInt();val count=minOf(512,n-pos).coerceAtLeast(1);val buf=ShortArray(count){i->val t=(pos+i).toDouble()/rate;if(t<0.025)(sin(2*PI*(if(index%(beats*division)==0)1600 else 1050)*t)*exp(-t*180)*22000*volume).toInt().toShort() else 0};val written=track.write(buf,0,count);if(written<=0)break;pos+=written;if(pos>=n){pos=0;index++}}}finally{running=false;track.release()}}.also{it.start()}}
 @Synchronized fun stop(){running=false}
 fun active()=running
}
