package com.ruoyi.xkd.protocol.codec;

import java.util.Arrays;

import org.springframework.stereotype.Component;

import com.ruoyi.xkd.protocol.constants.AntennaProtocolConstants;
import com.ruoyi.xkd.protocol.model.AntennaFrame;

@Component
public class AntennaFrameCodec
{
    public byte[] encode(int cmd, byte[] payload)
    {
        if (payload == null)
        {
            payload = new byte[0];
        }

        int length = 1 + payload.length;
        int checksum = checksum(cmd, payload);

        // 预估最大长度：帧头1 + (长度2 + 命令字1 + 载荷N + 校验和1) * 2(最坏全部转义) + 帧尾1
        int maxLen = 1 + (2 + 1 + payload.length + 1) * 2 + 1;
        byte[] escaped = new byte[maxLen];
        int writeIdx = 0;

        // 写入帧头
        escaped[writeIdx++] = (byte) AntennaProtocolConstants.FRAME_FLAG;

        // 写入并转义 长度高位、长度低位、命令字
        writeIdx = writeAndEscape(escaped, writeIdx, (length >> 8) & 0xFF);
        writeIdx = writeAndEscape(escaped, writeIdx, length & 0xFF);
        writeIdx = writeAndEscape(escaped, writeIdx, cmd & 0xFF);

        // 写入并转义 载荷
        for (byte b : payload)
        {
            writeIdx = writeAndEscape(escaped, writeIdx, b & 0xFF);
        }

        // 写入并转义 校验和
        writeIdx = writeAndEscape(escaped, writeIdx, checksum);

        // 写入帧尾
        escaped[writeIdx++] = (byte) AntennaProtocolConstants.FRAME_FLAG;

        // 截取真实长度的数据返回 (System.arraycopy 极快)
        return Arrays.copyOf(escaped, writeIdx);
    }

    /**
     * 辅助方法：将单个字节写入缓冲区，如果需要转义则执行转义操作
     */
    private int writeAndEscape(byte[] buffer, int writeIdx, int value)
    {
        if (value == AntennaProtocolConstants.FRAME_FLAG)
        {
            buffer[writeIdx++] = (byte) AntennaProtocolConstants.ESCAPE;
            buffer[writeIdx++] = (byte) AntennaProtocolConstants.ESCAPE_7E;
        }
        else if (value == AntennaProtocolConstants.ESCAPE)
        {
            buffer[writeIdx++] = (byte) AntennaProtocolConstants.ESCAPE;
            buffer[writeIdx++] = (byte) AntennaProtocolConstants.ESCAPE_7D;
        }
        else
        {
            buffer[writeIdx++] = (byte) value;
        }
        return writeIdx;
    }

    public AntennaFrame decode(byte[] data, int length)
    {
        if (data == null || length < 6)
        {
            throw new IllegalArgumentException("协议帧长度不足");
        }

        if ((data[0] & 0xFF) != AntennaProtocolConstants.FRAME_FLAG
                || (data[length - 1] & 0xFF) != AntennaProtocolConstants.FRAME_FLAG)
        {
            throw new IllegalArgumentException("协议帧起止符错误");
        }

        // 去转义（直接传入原始 byte[] 避免无意义的拷贝）
        byte[] unescaped = unescape(data, length);

        int frameLength = ByteCodec.readU16(unescaped, 1);
        int cmd = unescaped[3] & 0xFF;

        if (frameLength < 1)
        {
            throw new IllegalArgumentException("协议帧长度字段错误");
        }

        int payloadLength = frameLength - 1;
        int payloadStart = 4;
        int payloadEnd = payloadStart + payloadLength;

        if (payloadEnd >= unescaped.length)
        {
            throw new IllegalArgumentException("协议帧参数体长度越界");
        }

        byte[] payload = Arrays.copyOfRange(unescaped, payloadStart, payloadEnd);
        int actualChecksum = unescaped[payloadEnd] & 0xFF;
        int expectedChecksum = checksum(cmd, payload);

        if (actualChecksum != expectedChecksum)
        {
            throw new IllegalArgumentException("协议帧校验失败，expected="
                    + expectedChecksum + ", actual=" + actualChecksum);
        }

        AntennaFrame frame = new AntennaFrame();
        frame.setCmd(cmd);
        frame.setLength(frameLength);
        frame.setPayload(payload);
        frame.setChecksum(actualChecksum);
        
        // 保存一份截断后真实的原始数据，供上层日志记录使用
        frame.setRawFrame(Arrays.copyOf(data, length));

        return frame;
    }

    private byte[] unescape(byte[] raw, int length)
    {
        // 预分配最大可能长度，绝对不需要中途扩容
        byte[] unescaped = new byte[length];
        int writeIdx = 0;

        unescaped[writeIdx++] = raw[0]; // 写入帧头

        for (int i = 1; i < length - 1; i++)
        {
            int value = raw[i] & 0xFF;

            if (value == AntennaProtocolConstants.ESCAPE)
            {
                if (i + 1 >= length - 1)
                {
                    throw new IllegalArgumentException("转义字节不完整");
                }

                int next = raw[++i] & 0xFF;

                if (next == AntennaProtocolConstants.ESCAPE_7E)
                {
                    unescaped[writeIdx++] = (byte) AntennaProtocolConstants.FRAME_FLAG;
                }
                else if (next == AntennaProtocolConstants.ESCAPE_7D)
                {
                    unescaped[writeIdx++] = (byte) AntennaProtocolConstants.ESCAPE;
                }
                else
                {
                    throw new IllegalArgumentException("非法转义序列：7D "
                            + String.format("%02X", next));
                }
            }
            else
            {
                unescaped[writeIdx++] = (byte) value;
            }
        }

        unescaped[writeIdx++] = raw[length - 1]; // 写入帧尾

        // 最终返回时截取实际长度 (内部使用高速内存拷贝 System.arraycopy)
        return Arrays.copyOf(unescaped, writeIdx);
    }

    private int checksum(int cmd, byte[] payload)
    {
        int sum = cmd & 0xFF;

        if (payload != null)
        {
            for (byte b : payload)
            {
                sum += b & 0xFF;
            }
        }

        return sum & 0xFF;
    }
}