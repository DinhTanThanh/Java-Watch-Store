import os, glob, re

target_dir = r'd:\Java_Watch\demo\src\main\resources\templates\user'
files = glob.glob(os.path.join(target_dir, '*.html'))

admin_link = '            <a sec:authorize="hasRole(\'ROLE_ADMIN\')" class="text-tertiary hover:text-yellow-500 transition-colors duration-300 hover:opacity-80 scale-100 active:scale-95 transition-transform font-bold" href="/bangdieukhien">ADMIN</a>'

auth_links = '''            <a sec:authorize="isAuthenticated()" href="/thongtincanhan" class="hover:opacity-80 transition-opacity scale-100 active:scale-95 transition-transform">
                <span class="material-symbols-outlined">person</span>
            </a>
            <a sec:authorize="!isAuthenticated()" href="/dangnhap" class="hover:opacity-80 transition-opacity scale-100 active:scale-95 transition-transform">
                <span class="material-symbols-outlined">login</span>
            </a>
            <a sec:authorize="isAuthenticated()" href="/dangxuat" class="hover:opacity-80 transition-opacity scale-100 active:scale-95 transition-transform">
                <span class="material-symbols-outlined">logout</span>
            </a>'''

old_thongtin = '''            <a href="/thongtincanhan" class="hover:opacity-80 transition-opacity scale-100 active:scale-95 transition-transform">
                <span class="material-symbols-outlined">person</span>
            </a>'''

for f in files:
    if os.path.basename(f) == 'Home.html': continue
    with open(f, 'r', encoding='utf-8') as file:
        content = file.read()
    
    modified = False
    
    if 'ADMIN</a>' not in content:
        # We need to find the CUA HANG link to insert after it
        cua_hang_pattern = re.compile(r'(<a [^>]*?href="/cuahang"[^>]*?>CỬA HÀNG</a>\s*)(</div>)', re.IGNORECASE)
        match = cua_hang_pattern.search(content)
        if match:
            content = cua_hang_pattern.sub(r'\g<1>' + admin_link + r'\n        \g<2>', content)
            modified = True
            
    if old_thongtin in content:
        content = content.replace(old_thongtin, auth_links)
        modified = True
        
    if modified:
        with open(f, 'w', encoding='utf-8') as file:
            file.write(content)
        print(f'Updated {os.path.basename(f)}')
