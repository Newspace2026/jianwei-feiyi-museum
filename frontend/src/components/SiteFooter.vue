<template>
  <footer class="site-footer">
    <div class="footer-main container">
      <div class="footer-brand">
        <div class="brand">
          <span class="brand-seal">見</span>
          <span class="brand-copy"><strong>见微</strong><small>非物质文化遗产数字馆</small></span>
        </div>
        <p>以微见著，让非遗回到生活。<br />在时间深处，看见手艺与人的温度。</p>
      </div>
      <div class="footer-columns">
        <div>
          <h4>探索</h4>
          <RouterLink to="/heritage">非遗馆藏</RouterLink>
          <RouterLink to="/#activities">岁时雅集</RouterLink>
          <RouterLink to="/#about">关于见微</RouterLink>
        </div>
        <div>
          <h4>参与</h4>
          <RouterLink to="/login">用户登录</RouterLink>
          <RouterLink to="/register">创建账号</RouterLink>
          <RouterLink to="/admin">管理后台</RouterLink>
        </div>
        <div class="footer-note">
          <h4>今日箴言</h4>
          <p>“技在手，艺在心，传在人间。”</p>
        </div>
      </div>
    </div>
    <div class="footer-bottom container">
      <span>© 2026 见微 · 非物质文化遗产数字馆</span>
      <span>课程设计项目 · 内容仅作文化展示</span>
    </div>
  </footer>
</template>
