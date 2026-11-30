import json
import time
import argparse
import random
import os
import sys
from playwright.sync_api import sync_playwright

JS_FUNC = """
async (url) => {
    try {
        const r = await fetch(url, { headers: { 'x-requested-with': 'XMLHttpRequest' } });
        const text = await r.text();
        return { status: r.status, text: text };
    } catch (e) {
        return { status: 500, text: e.toString() };
    }
}
"""

CATEGORIES = {
    "Summary": "all",
    "Offensive": "offensive",
    "Defensive": "defensive",
    "Passing": "passing"
}

def request_page(page, url):
    for attempt in range(3):
        try:
            res = page.evaluate(JS_FUNC, url)
            if res['status'] == 200:
                try:
                    data = json.loads(res['text'])
                    if "playerTableStats" in data:
                        return data
                except:
                    pass
        except Exception as e:
            print(f"Excepcion en fetch: {e}")
        
        if attempt < 2:
            time.sleep(random.uniform(10, 20))
    return None

def fetch_category(league_key, cat_name, subcategory, cdp_url, out_dir):
    with open("scraper/leagues.json", "r") as f:
        leagues = json.load(f)
    
    league_info = leagues[league_key]
    stage_id = league_info["stageId"]
    tournament_options = league_info.get("tournamentOptions", 2)
    
    cat_dir = os.path.join(out_dir, cat_name)
    os.makedirs(cat_dir, exist_ok=True)
    
    ok_count = 0
    fail_count = 0

    with sync_playwright() as p:
        browser = p.chromium.connect_over_cdp(cdp_url)
        page = [pg for ctx in browser.contexts for pg in ctx.pages if "whoscored.com" in pg.url][0]
        origin = page.evaluate("location.origin")
        
        base_url = f"{origin}/statisticsfeed/1/getplayerstatistics?category=summary&subcategory={subcategory}&statsAccumulationType=0&isCurrent=true&stageId={stage_id}&tournamentOptions={tournament_options}&page=1&numberOfPlayersToPick=100&sortBy=Rating"
        initial_data = request_page(page, base_url)
        if not initial_data: 
            print(f"Error inicial en {league_key} - {cat_name}")
            return 0, 1
        
        total_pages = initial_data["paging"]["totalPages"]
        print(f"Descargando {league_key} - {cat_name}: {total_pages} paginas")
        
        for p_num in range(1, total_pages + 1):
            cache_file = os.path.join(cat_dir, f"page_{p_num}.json")
            
            if os.path.exists(cache_file):
                ok_count += 1
                continue
            
            data = request_page(page, base_url.replace("page=1", f"page={p_num}"))
            if data:
                with open(cache_file, "w", encoding="utf-8") as f:
                    json.dump(data, f, ensure_ascii=False)
                ok_count += 1
            else:
                fail_count += 1
            
            time.sleep(random.uniform(5, 10))
            
    return ok_count, fail_count

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--league", required=True)
    parser.add_argument("--cdp", default="http://localhost:9222")
    parser.add_argument("--out")
    args = parser.parse_args()
    
    out_dir = args.out if args.out else f"scraper/cache/{args.league}"
    
    total_ok = 0
    total_fail = 0
    
    for cat_name, subcat in CATEGORIES.items():
        ok, fail = fetch_category(args.league, cat_name, subcat, args.cdp, out_dir)
        total_ok += ok
        total_fail += fail
        
    print(f"Resumen {args.league}: {total_ok} paginas OK, {total_fail} fallidas")
    if total_fail > 0:
        sys.exit(1)
    else:
        sys.exit(0)
