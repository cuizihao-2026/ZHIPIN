import httpx
from typing import Any
import re


def web_search_sync(query: str, num_results: int = 5) -> dict[str, Any]:
    """
    同步版本的联网搜索
    使用 Bing 搜索
    """
    try:
        # Bing 搜索
        url = "https://www.bing.com/search"
        params = {
            "q": query,
            "count": num_results
        }

        headers = {
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language": "zh-CN,zh;q=0.9,en;q=0.8"
        }

        with httpx.Client(timeout=10.0, follow_redirects=True) as client:
            response = client.get(url, params=params, headers=headers)
            html = response.text

        # 解析 Bing 搜索结果
        results = []

        # 提取搜索结果
        # Bing 搜索结果的正则匹配
        result_pattern = r'<li class="b_algo">(.*?)</li>'
        title_pattern = r'<h2><a[^>]*>(.*?)</a></h2>'
        snippet_pattern = r'<p[^>]*>(.*?)</p>'
        url_pattern = r'<a[^>]*href="(https?://[^"]+)"[^>]*>'

        result_blocks = re.findall(result_pattern, html, re.DOTALL)[:num_results]

        def clean_html(text):
            clean = re.sub(r'<[^>]+>', '', text)
            clean = clean.strip()
            return clean

        for block in result_blocks:
            title_match = re.search(title_pattern, block, re.DOTALL)
            snippet_match = re.search(snippet_pattern, block, re.DOTALL)
            url_match = re.search(url_pattern, block, re.DOTALL)

            if title_match:
                title = clean_html(title_match.group(1))
                snippet = clean_html(snippet_match.group(1)) if snippet_match else ""
                link = url_match.group(1) if url_match else ""

                if title:
                    results.append({
                        "title": title[:100],
                        "snippet": snippet[:200] if snippet else title[:200],
                        "url": link
                    })

        # 如果正则匹配失败，使用更简单的方法
        if not results:
            # 尝试提取纯文本内容
            text_content = re.sub(r'<[^>]+>', ' ', html)
            text_content = re.sub(r'\s+', ' ', text_content)

            # 提取关键信息
            if len(text_content) > 100:
                # 截取前500字符作为结果
                summary = text_content[:500].strip()
                results.append({
                    "title": f"关于「{query}」的搜索结果",
                    "snippet": summary,
                    "url": ""
                })

        if not results:
            return {
                "text": f"搜索「{query}」未找到相关结果。请尝试其他关键词。",
                "results": []
            }

        result_text = f"搜索「{query}」的结果：\n\n"
        for i, r in enumerate(results[:num_results], 1):
            result_text += f"[{i}] {r['title']}\n"
            if r['snippet']:
                result_text += f"   {r['snippet'][:150]}\n"
            if r['url']:
                result_text += f"   链接: {r['url']}\n"
            result_text += "\n"

        return {
            "text": result_text,
            "results": results[:num_results]
        }

    except httpx.TimeoutException:
        return {
            "text": f"搜索「{query}」超时，请稍后重试。",
            "results": []
        }
    except Exception as e:
        return {
            "text": f"联网搜索失败: {str(e)}。请检查网络连接。",
            "results": []
        }


def web_search_simple(query: str) -> dict[str, Any]:
    """
    简单搜索 - 使用搜索引擎的即时答案
    """
    try:
        # 使用搜狗搜索的即时答案
        url = "https://www.sogou.com/web"
        params = {"query": query}

        headers = {
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
        }

        with httpx.Client(timeout=8.0, follow_redirects=True) as client:
            response = client.get(url, params=params, headers=headers)
            html = response.text

        # 提取摘要
        text = re.sub(r'<[^>]+>', ' ', html)
        text = re.sub(r'\s+', ' ', text).strip()

        if len(text) > 50:
            return {
                "text": f"根据搜索结果：{text[:300]}...",
                "results": []
            }
        else:
            return {
                "text": f"搜索「{query}」未找到直接答案。",
                "results": []
            }

    except Exception as e:
        return {
            "text": f"搜索失败: {str(e)}",
            "results": []
        }
